package eternia.admin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Copies of every player, made by themselves: when they join, just before they die, and every {@link #MINUTES} minutes. */
final class Keep {
    private Keep() {}
    static final int MINUTES = 15;
    enum Why {
        JOIN("when they joined", 2), DEATH("just before they died", 5), TIME("while they played", 5), STAFF("before you changed them", 3);
        final String said; final int most;
        Why(String said, int most) { this.said = said; this.most = most; }
    }
    record Copy(long time, Why why, CompoundTag all) {
        int items() { int n = 0; var items = all.getCompoundOrEmpty("items"); for (String k : items.keySet()) n += items.getCompoundOrEmpty(k).getIntOr("count", 1); return n; }
    }
    /** Oldest first. Only players who are online. */
    private static final Map<UUID, List<Copy>> COPIES = new HashMap<>();

    static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) add(p, Why.JOIN); });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> COPIES.remove(e.getEntity().getUUID()));
        bus.addListener(EventPriority.HIGHEST, (LivingDeathEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && !p.getInventory().isEmpty()) add(p, Why.DEATH); });
        bus.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p && p.tickCount % (MINUTES * 1200) == 600 && p.isAlive() && !p.isSpectator() && p.tickCount > 600) add(p, Why.TIME); });
    }
    private static Path file(MinecraftServer s, UUID id) { return Trail.folder(s).resolve("players").resolve(id + ".dat"); }
    static List<Copy> of(ServerPlayer p) { return COPIES.computeIfAbsent(p.getUUID(), id -> read(file(Staff.server(p), id))); }

    static void add(ServerPlayer p, Why why) {
        if (eternia.creation.Creation.pending(p)) return;
        var all = of(p);
        all.add(new Copy(System.currentTimeMillis(), why, Snapshot.take(p)));
        if (all.stream().filter(c -> c.why == why).count() > why.most) all.remove(all.stream().filter(c -> c.why == why).findFirst().get());
        var root = new CompoundTag(); var list = new ListTag(); root.put("copies", list);
        for (var c : all) { var t = new CompoundTag(); t.putLong("time", c.time); t.putString("why", c.why.name()); t.put("all", c.all); list.add(t); }   // copies never change, so another thread may read them
        var to = file(Staff.server(p), p.getUUID());
        Trail.later(() -> { try { Files.createDirectories(to.getParent()); NbtIo.writeCompressed(root, to); } catch (IOException e) { org.slf4j.LoggerFactory.getLogger("EterniaAdmin").error("Could not save a copy of a player", e); } });
    }
    private static List<Copy> read(Path from) {
        var out = new ArrayList<Copy>();
        if (Files.exists(from)) try {
            for (Tag x : NbtIo.readCompressed(from, NbtAccounter.unlimitedHeap()).getListOrEmpty("copies"))
                if (x instanceof CompoundTag t) out.add(new Copy(t.getLongOr("time", 0), Why.valueOf(t.getStringOr("why", "TIME")), t.getCompoundOrEmpty("all")));
        } catch (IOException | RuntimeException e) { org.slf4j.LoggerFactory.getLogger("EterniaAdmin").warn("Copies of {} could not be read: {}", from.getFileName(), e.toString()); }
        return out;
    }
    static void clear() { COPIES.clear(); }

    static Copy at(ServerPlayer p, long time) { for (var c : of(p)) if (c.time == time) return c; return null; }
    /** Gives back what a copy holds. What they have now is copied first, so this can be undone as well. */
    static void give(ServerPlayer p, Copy c, boolean powers) {
        add(p, Why.STAFF);
        if (powers) Snapshot.put(p, c.all.copy(), false); else Snapshot.items(p, c.all.copy(), true);
    }
}
