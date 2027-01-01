package eternia.death;

import com.eternia.dungeons.DungeonRarity;
import com.eternia.dungeons.DungeonRuntime;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import eternia.fun.Fun;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * How much dying costs, by where you are (GOD/Noxys, 30 Dec 2026): nothing in a safe zone; a body to fetch in the wild;
 * and in a dead zone a body without any shortcut to it. Borders are PROVISIONAL. Rules: docs/DEATH.md.
 */
public final class Zones {
    private Zones() {}

    public enum Zone {
        SAFE("SAFE ZONE", "{+You lose nothing if you die here.} Nobody can fight you.", 0x7ee08a),
        WILD("WILD ZONE", "Players can **kill you and loot your body** here.", 0xffc861),
        DEAD("DEAD ZONE", "{-No Soul Run. No dogs.} **Walk back**, or a **friend revives you**.", 0xff5147);
        final String title, line; final int color;
        Zone(String title, String line, int color) { this.title = title; this.line = line; this.color = color; }
        static Zone of(int i) { return values()[Math.clamp(i, 0, 2)]; }
    }

    /** Blocks around a dragon's den and around a living mythical beast that count as theirs. A dug den lies 40 blocks from its mouth and 18 below it, and the dragon keeps watch up there. */
    static final int DEN = 60, DEN_BELOW = 20, DEN_ABOVE = 45, BEAST = 64;

    /** Whether a safe zone that an operator drew comes this near. */
    public static boolean safeWithin(ServerLevel l, Vec3 at, int near) { return at(l, at) == Zone.SAFE || Drawn.of(l).safe(l, at, near); }
    /** Launch tests only: draws a zone, or wipes the ones here when {@code zone} is null. */
    public static void test(ServerLevel l, Vec3 at, Zone zone, int r) { if (zone == null) Drawn.of(l).wipe(l, at); else Drawn.of(l).draw(l, at, zone, r); }
    /** The zone of a place. What an operator drew wins over everything else; the newest drawing wins over older ones. */
    public static Zone at(ServerLevel l, Vec3 at) {
        var drawn = Drawn.of(l).find(l, at);
        if (drawn != null) return drawn;
        var pos = BlockPos.containing(at);
        if (eternia.city.Capital.zone(l, pos) || l.dimension().equals(eternia.creation.WhiteRoom.DIMENSION) || l.dimension().equals(eternia.progress.Sanctum.DIMENSION)) return Zone.SAFE;
        if (l.dimension().equals(eternia.science.Stars.XENAR)) return Zone.DEAD;
        if (DungeonRuntime.passing(l.dimension())) { var run = DungeonRuntime.at(pos); return run != null && !run.collapsed() && run.rarity().ordinal() >= DungeonRarity.EPIC.ordinal() ? Zone.DEAD : Zone.WILD; }
        if (eternia.dragonkind.Dens.near(l, pos, DEN, DEN_BELOW, DEN_ABOVE)) return Zone.DEAD;
        return beast(l, at) != null ? Zone.DEAD : Zone.WILD;
    }
    /** A living mythical beast close enough to make this its place, or null. */
    static eternia.mythical.MythicalBeast beast(ServerLevel l, Vec3 at) {
        var all = l.getEntitiesOfClass(eternia.mythical.MythicalBeast.class, AABB.ofSize(at, BEAST * 2, BEAST * 2, BEAST * 2), e -> e.isAlive() && e.position().distanceTo(at) < BEAST);
        return all.isEmpty() ? null : all.getFirst();
    }
    /** Whether these two can hurt each other where they stand. */
    public static boolean fair(ServerPlayer a, ServerPlayer b) { return of(a) != Zone.SAFE && of(b) != Zone.SAFE; }
    public static Zone of(ServerPlayer p) { return at((ServerLevel) p.level(), p.position()); }

    // ---- the warning -----------------------------------------------------------------------------------------------

    private static final class Seen { Zone zone; int since; }
    private static final Map<ServerPlayer, Seen> SEEN = new WeakHashMap<>();
    static Zone seen(ServerPlayer p) { var s = SEEN.get(p); return s == null ? null : s.zone; }

    /** Every half second for each player. Walking along a border says something once every three seconds at most. */
    static void look(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator() || eternia.creation.Creation.pending(p)) return;
        var now = of(p);
        var s = SEEN.get(p);
        if (s != null && (s.zone == now || p.tickCount - s.since < 60)) return;
        boolean first = s == null;
        if (first) SEEN.put(p, s = new Seen());
        s.zone = now; s.since = p.tickCount;
        if (first && now == Zone.WILD) return;   // where most of the world is
        Fun.cheer(p, now.title, now.line, now.color);
        if (now == Zone.DEAD) { Fallen.sound(p, SoundEvents.BELL_BLOCK, 1, .5f); Fallen.sound(p, SoundEvents.WARDEN_HEARTBEAT, 1.5f, .8f); }
        else Fallen.sound(p, SoundEvents.NOTE_BLOCK_CHIME.value(), .8f, now == Zone.SAFE ? 1.4f : .8f);
    }

    // ---- zones an operator draws -----------------------------------------------------------------------------------

    static final class Drawn extends SavedData {
        private static final SavedDataType<Drawn> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia", "zones"), Drawn::new, CompoundTag.CODEC.xmap(Drawn::new, m -> m.data), null);
        private final CompoundTag data;
        Drawn() { this(new CompoundTag()); }
        private Drawn(CompoundTag d) { data = d.copy(); }
        static Drawn of(ServerLevel l) { return l.getServer().overworld().getDataStorage().computeIfAbsent(TYPE); }
        private ListTag list() { return data.getListOrEmpty("zones"); }
        private static boolean holds(CompoundTag z, ServerLevel l, Vec3 at) {
            double x = at.x - z.getDoubleOr("x", 0), y = at.z - z.getDoubleOr("z", 0), r = z.getIntOr("r", 0);
            return x * x + y * y <= r * r && z.getStringOr("dim", "").equals(l.dimension().identifier().toString());
        }
        Zone find(ServerLevel l, Vec3 at) {
            var all = list();
            for (int i = all.size() - 1; i >= 0; i--) if (all.get(i) instanceof CompoundTag z && holds(z, l, at)) return Zone.of(z.getIntOr("zone", 1));
            return null;
        }
        boolean safe(ServerLevel l, Vec3 at, int near) {
            for (Tag t : list()) if (t instanceof CompoundTag z && Zone.of(z.getIntOr("zone", 1)) == Zone.SAFE && z.getStringOr("dim", "").equals(l.dimension().identifier().toString())
                && Math.hypot(at.x - z.getDoubleOr("x", 0), at.z - z.getDoubleOr("z", 0)) <= near + z.getIntOr("r", 0)) return true;
            return false;
        }
        void draw(ServerLevel l, Vec3 at, Zone zone, int r) {
            var z = new CompoundTag(); var all = list().copy();
            z.putString("dim", l.dimension().identifier().toString()); z.putDouble("x", at.x); z.putDouble("z", at.z); z.putInt("r", r); z.putInt("zone", zone.ordinal());
            all.add(z); data.put("zones", all); setDirty();
        }
        int wipe(ServerLevel l, Vec3 at) {
            var left = new ListTag(); int gone = 0;
            for (Tag t : list()) if (t instanceof CompoundTag z && holds(z, l, at)) gone++; else left.add(t.copy());
            data.put("zones", left); setDirty();
            return gone;
        }
    }

    static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener((LivingIncomingDamageEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer hit && e.getSource().getEntity() instanceof ServerPlayer by && hit != by && (of(hit) == Zone.SAFE || of(by) == Zone.SAFE)) e.setCanceled(true);
        });
        bus.addListener((RegisterCommandsEvent e) -> {
            var root = Commands.literal("zone").executes(c -> { var p = c.getSource().getPlayerOrException(); var z = of(p); Fallen.tell(p, "**" + z.title + "** • " + z.line); return z.ordinal() + 1; });
            var set = Commands.literal("set").requires(c -> c.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER));
            for (var z : Zone.values()) set.then(Commands.literal(z.name().toLowerCase(java.util.Locale.ROOT)).then(Commands.argument("radius", IntegerArgumentType.integer(1, 10000)).executes(c -> {
                var p = c.getSource().getPlayerOrException(); int r = IntegerArgumentType.getInteger(c, "radius");
                Drawn.of(p.level()).draw(p.level(), p.position(), z, r);
                Fallen.tell(p, "**" + z.title + "** drawn, **" + r + " blocks** around you, from the bottom to the sky. {+/zone clear} removes it.");
                return 1;
            })));
            root.then(set);
            root.then(Commands.literal("clear").requires(c -> c.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)).executes(c -> {
                var p = c.getSource().getPlayerOrException(); int n = Drawn.of(p.level()).wipe(p.level(), p.position());
                Fallen.tell(p, n == 0 ? "No drawn zone here." : "**" + n + (n == 1 ? " zone" : " zones") + "** removed.");
                return n;
            }));
            e.getDispatcher().register(root);
        });
        for (var z : Zone.values()) eternia.playtest.TestMenu.add("Me", "Make a " + z.title.toLowerCase(java.util.Locale.ROOT), "24 blocks around you.", "zone set " + z.name().toLowerCase(java.util.Locale.ROOT) + " 24", eternia.playtest.TestMenu.CLOSE);
        eternia.playtest.TestMenu.add("Me", "Remove zones here", "The ones you made.", "zone clear", eternia.playtest.TestMenu.CLOSE);
    }
}
