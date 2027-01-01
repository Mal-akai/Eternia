package eternia.admin;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Who changed which block, and who took what out of which chest, for the last {@link #DAYS} days. Lets an operator see who
 * did it and put it back ({@link Undo}).
 *
 * <p>While somebody acts, they are {@link #now}; every block that changes in that time is theirs (see the mixins). That
 * covers hands, arrows, TNT, explosions and abilities. Land that changes on its own (growth, weather, disasters) is not kept.
 */
public final class Trail {
    private Trail() {}
    public static final int DAYS = 7;
    /** The oldest tenth goes when there are more than this many (about 100 bytes each). */
    static int most = 400_000;
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("EterniaAdmin");

    /** A player, or (without a uuid) a thing such as Creeper or Fire. */
    record Who(int id, UUID uuid, String name) {}

    /** One block that changed ({@code item} is empty), or items that left a chest (count above 0) or went into it (below 0). */
    static final class Change {
        long id, time, pos; Who who; ResourceKey<Level> dim; BlockState from, to; CompoundTag tag; ItemStack item = ItemStack.EMPTY; int count; boolean undone;
        BlockPos at() { return BlockPos.of(pos); }
        boolean items() { return !item.isEmpty(); }
    }

    // ---- who is acting right now ----

    private static Who now;
    private static boolean on = true;
    public static boolean watching() { return now != null; }
    /** From here on, what changes is this player's doing. Give what this returns to {@link #end}. */
    public static Who begin(ServerPlayer p) { var was = now; now = on ? who(p.getUUID(), p.getScoreboardName()) : null; return was; }
    public static Who begin(String thing) { var was = now; now = on ? who(null, thing) : null; return was; }
    public static void end(Who was) { now = was; }
    /** Who lit the fires that burn now. Whatever a fire burns or lights is the doing of whoever lit the first one. */
    private static final Map<Long, Who> LIT = new java.util.LinkedHashMap<>() { @Override protected boolean removeEldestEntry(Map.Entry<Long, Who> e) { return size() > 5000; } };
    public static Who fire(BlockPos at) { var by = LIT.get(at.asLong()); if (by == null) return begin("Fire"); var was = now; now = on ? by : null; return was; }
    public static Who blast(ServerExplosion e) {
        if (e.getIndirectSourceEntity() instanceof ServerPlayer p) return begin(p);
        if (now != null) return now;   // a player did something that exploded, such as a bed in the Nether
        var by = e.getIndirectSourceEntity() != null ? e.getIndirectSourceEntity() : e.getDirectSourceEntity();
        return begin(by == null ? "Explosion" : by.getType().getDescription().getString());
    }
    public static void as(ServerPlayer p, Runnable work) { var was = begin(p); try { work.run(); } finally { end(was); } }

    static boolean on() { return on; }
    static void on(boolean to) { on = to; }

    // ---- what is remembered ----

    private static final ArrayList<Change> ALL = new ArrayList<>();
    private static final List<Who> PEOPLE = new ArrayList<>();
    private static final Map<Object, Who> BY_KEY = new HashMap<>();
    private static long next = 1;

    static Who who(UUID id, String name) {
        Object key = id == null ? name : id;
        var w = BY_KEY.get(key);
        if (w != null && w.name.equals(name)) return w;
        w = new Who(w == null ? PEOPLE.size() : w.id, id, name);
        if (w.id == PEOPLE.size()) PEOPLE.add(w); else PEOPLE.set(w.id, w);
        BY_KEY.put(key, w);
        var said = w; write(o -> person(o, said));
        return w;
    }
    static Who who(int id) { return id >= 0 && id < PEOPLE.size() ? PEOPLE.get(id) : null; }
    /** The same player after a new name is another object, so compare the number. */
    static boolean same(Who a, Who b) { return a != null && b != null && a.id == b.id; }
    static int size() { return ALL.size(); }

    public static void block(ServerLevel l, BlockPos pos, BlockState to) {
        if (l.isOutsideBuildHeight(pos)) return;
        var from = l.getBlockState(pos);
        // A door that opens or a fence that connects is no change worth keeping. A second slab on a slab is.
        if (from.getBlock() == to.getBlock() && !(from != to && from.getBlock() instanceof SlabBlock && from.getValue(SlabBlock.TYPE) != to.getValue(SlabBlock.TYPE))) return;
        var c = new Change();
        c.pos = pos.asLong(); c.from = from; c.to = to; c.dim = l.dimension();
        var be = from.hasBlockEntity() ? l.getBlockEntity(pos) : null;
        if (be != null) c.tag = be.saveWithFullMetadata(l.registryAccess());
        add(c);
        if (to.getBlock() instanceof BaseFireBlock) LIT.put(c.pos, now); else LIT.remove(c.pos);
    }
    static void items(ServerPlayer p, BlockPos at, ItemStack what, int taken) {
        if (!on || taken == 0) return;
        var c = new Change();
        c.pos = at.asLong(); c.dim = p.level().dimension(); c.item = what.copyWithCount(1); c.count = taken;
        c.from = c.to = Blocks.AIR.defaultBlockState();
        var was = begin(p); try { add(c); } finally { end(was); }
    }
    private static void add(Change c) {
        c.id = next++; c.time = System.currentTimeMillis(); c.who = now;
        ALL.add(c);
        write(o -> change(o, c));
        if (ALL.size() > most) ALL.subList(0, most / 10).clear();
    }
    static void undone(Change c, boolean undone) { c.undone = undone; write(o -> { o.writeByte('U'); o.writeLong(c.id); o.writeBoolean(undone); }); }

    // ---- questions, newest first ----

    /** {@code who} or {@code dim} null means any; {@code r} below 0 means everywhere. Sideways distance only, so cellars count. */
    static List<Change> find(Who who, ResourceKey<Level> dim, BlockPos at, int r, long since, boolean undone) {
        var out = new ArrayList<Change>();
        for (int i = ALL.size() - 1; i >= 0; i--) {
            var c = ALL.get(i);
            if (c.time < since) break;
            if (c.undone != undone || who != null && !same(c.who, who) || dim != null && c.dim != dim) continue;
            if (r >= 0 && (Math.abs(BlockPos.getX(c.pos) - at.getX()) > r || Math.abs(BlockPos.getZ(c.pos) - at.getZ()) > r)) continue;
            out.add(c);
        }
        return out;
    }
    static List<Change> at(ResourceKey<Level> dim, BlockPos at, int limit) {
        var out = new ArrayList<Change>(); long pos = at.asLong();
        for (int i = ALL.size() - 1; i >= 0 && out.size() < limit; i--) { var c = ALL.get(i); if (c.pos == pos && c.dim == dim) out.add(c); }
        return out;
    }

    // ---- the file: only ever added to while the server runs, tidied when it starts ----

    private interface Line { void to(DataOutputStream o) throws IOException; }
    private static final ByteArrayOutputStream PENDING = new ByteArrayOutputStream();
    private static final DataOutputStream OUT = new DataOutputStream(PENDING);
    private static final Map<BlockState, Integer> STATES = new IdentityHashMap<>();
    private static final Map<ResourceKey<Level>, Integer> DIMS = new HashMap<>();
    private static ExecutorService disk;
    private static Path file;
    private static MinecraftServer server;

    static Path folder(MinecraftServer s) { return s.getWorldPath(LevelResource.ROOT).resolve("eternia_admin"); }

    private static void write(Line line) { if (file != null) try { line.to(OUT); } catch (IOException e) { LOG.error("Could not note a change", e); } }
    private static void person(DataOutputStream o, Who w) throws IOException {
        o.writeByte('W'); o.writeInt(w.id); o.writeBoolean(w.uuid != null);
        if (w.uuid != null) { o.writeLong(w.uuid.getMostSignificantBits()); o.writeLong(w.uuid.getLeastSignificantBits()); }
        o.writeUTF(w.name);
    }
    private static int state(DataOutputStream o, BlockState s) throws IOException {
        var id = STATES.get(s); if (id != null) return id;
        STATES.put(s, id = STATES.size()); o.writeByte('S'); o.writeUTF(BlockStateParser.serialize(s)); return id;
    }
    private static int dim(DataOutputStream o, ResourceKey<Level> d) throws IOException {
        var id = DIMS.get(d); if (id != null) return id;
        DIMS.put(d, id = DIMS.size()); o.writeByte('D'); o.writeUTF(d.identifier().toString()); return id;
    }
    private static void change(DataOutputStream o, Change c) throws IOException {
        int dim = dim(o, c.dim);
        CompoundTag item = null;
        if (c.items()) { item = new CompoundTag(); item.put("i", ItemStack.CODEC.encodeStart(server.registryAccess().createSerializationContext(NbtOps.INSTANCE), c.item).getOrThrow()); }
        int from = item == null ? state(o, c.from) : 0, to = item == null ? state(o, c.to) : 0;
        o.writeByte(item == null ? 'B' : 'I'); o.writeLong(c.id); o.writeLong(c.time); o.writeInt(c.who.id); o.writeInt(dim); o.writeLong(c.pos); o.writeBoolean(c.undone);
        if (item != null) { o.writeInt(c.count); NbtIo.write(item, o); return; }
        o.writeInt(from); o.writeInt(to); o.writeBoolean(c.tag != null);
        if (c.tag != null) NbtIo.write(c.tag, o);
    }

    static void open(MinecraftServer s) {
        forget();
        server = s; var path = folder(s).resolve("trail.dat");
        long start = System.nanoTime();
        try {
            Files.createDirectories(path.getParent());
            if (Files.exists(path)) read(path);
            long old = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(DAYS);
            ALL.removeIf(c -> c.time < old);
            var fresh = path.resolveSibling("trail.new");
            try (var o = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(fresh)))) {
                for (var w : PEOPLE) person(o, w);
                for (var c : ALL) change(o, c);
            }
            Files.move(fresh, path, StandardCopyOption.REPLACE_EXISTING);
            file = path;
            disk = Executors.newSingleThreadExecutor(r -> { var t = new Thread(r, "Eternia admin files"); t.setDaemon(true); return t; });
        } catch (IOException | RuntimeException e) { LOG.error("The record of who changed what will not be saved this time", e); }
        LOG.info("Remembering {} changes of the last {} days ({} ms)", ALL.size(), DAYS, (System.nanoTime() - start) / 1_000_000);
    }
    private static void read(Path path) throws IOException {
        var states = new ArrayList<BlockState>(); var dims = new ArrayList<ResourceKey<Level>>(); var byId = new HashMap<Long, Change>();
        var ops = server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        try (var in = new DataInputStream(new BufferedInputStream(Files.newInputStream(path)))) {
            while (true) switch (in.readByte()) {
                case 'W' -> {
                    int id = in.readInt(); var uuid = in.readBoolean() ? new UUID(in.readLong(), in.readLong()) : null; var w = new Who(id, uuid, in.readUTF());
                    if (id == PEOPLE.size()) PEOPLE.add(w); else PEOPLE.set(id, w);
                    BY_KEY.put(uuid == null ? w.name : uuid, w);
                }
                case 'S' -> {
                    BlockState s;   // a block of a mod that is gone counts as air
                    try { s = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, in.readUTF(), false).blockState(); } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) { s = Blocks.AIR.defaultBlockState(); }
                    states.add(s);
                }
                case 'D' -> dims.add(ResourceKey.create(Registries.DIMENSION, Identifier.parse(in.readUTF())));
                case 'U' -> { var c = byId.get(in.readLong()); boolean undone = in.readBoolean(); if (c != null) c.undone = undone; }
                case 'B' -> { var c = head(in, dims); c.from = states.get(in.readInt()); c.to = states.get(in.readInt()); if (in.readBoolean()) c.tag = NbtIo.read(in); ALL.add(c); byId.put(c.id, c); }
                case 'I' -> {
                    var c = head(in, dims); c.count = in.readInt(); c.from = c.to = Blocks.AIR.defaultBlockState();
                    c.item = ItemStack.CODEC.parse(ops, NbtIo.read(in).get("i")).result().orElse(ItemStack.EMPTY);
                    if (c.items()) { ALL.add(c); byId.put(c.id, c); }
                }
                default -> throw new IOException("not a trail");
            }
        } catch (EOFException end) {   // the end, or the line that was being written when the server was killed
        } catch (IOException | RuntimeException e) { LOG.warn("Part of the record of who changed what could not be read: {}", e.toString()); }
    }
    private static Change head(DataInputStream in, List<ResourceKey<Level>> dims) throws IOException {
        var c = new Change(); c.id = in.readLong(); c.time = in.readLong(); c.who = PEOPLE.get(in.readInt()); c.dim = dims.get(in.readInt()); c.pos = in.readLong(); c.undone = in.readBoolean();
        next = Math.max(next, c.id + 1); return c;
    }

    /** Slow work with files, away from the game. Falls back to doing it at once. */
    static void later(Runnable work) { if (disk == null) work.run(); else disk.execute(work); }
    static void flush() {
        if (file == null || PENDING.size() == 0) return;
        byte[] bytes = PENDING.toByteArray(); PENDING.reset(); var to = file;
        later(() -> { try { Files.write(to, bytes, StandardOpenOption.CREATE, StandardOpenOption.APPEND); } catch (IOException e) { LOG.error("Could not save who changed what", e); } });
    }
    static void close() {
        flush();
        if (disk != null) { disk.shutdown(); try { if (!disk.awaitTermination(20, TimeUnit.SECONDS)) LOG.warn("Not everything was saved in time"); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }
        forget();
    }
    private static void forget() { ALL.clear(); LIT.clear(); PEOPLE.clear(); BY_KEY.clear(); STATES.clear(); DIMS.clear(); PENDING.reset(); next = 1; now = null; on = true; file = null; disk = null; server = null; }
    /** Launch test: saves, forgets and reads everything back. */
    static void reopen(MinecraftServer s) { boolean was = on; close(); open(s); on = was; }
}
