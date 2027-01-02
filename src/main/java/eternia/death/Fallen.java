package eternia.death;

import eternia.text.Voice;
import eternia.artisans.PlayerPoints;
import eternia.fun.Fun;
import eternia.text.Emphasis;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * What is left of a player who died (GOD/Noxys, 29 Dec 2026: "a way for players to get their bodies back in a fun but
 * balanced way rather than having to travel 5000 blocks away and dying 6 times on the way"). Everything they carried
 * stays with the body, slot by slot, together with part of their Tao. Rules: docs/DEATH.md.
 *
 * <p>Bodies are saved inside their owner's own player data, so items and inventory are always written together and can
 * be neither lost nor doubled by a crash. The figure lying in the world is only a picture of that record.
 */
public final class Fallen {
    private Fallen() {}

    /** Share of the Tao held that stays with the body, and runs that may fail before it comes home anyway. */
    static final double TAO = .2;
    /** Ticks of safety after waking up from a death at a player's hands. */
    static final int WOKEN = 200;
    public static final int TRIES = 3;
    /** Deaths this close together (ticks) make the Reaper faster, up to this many steps. */
    static final int MEMORY = 20 * 60 * 20, WORST = 4;
    private static final double TOUCH = 1.4, SEEN = 96;
    private static final String KEPT = "eternia_fallen";
    static final String MARK = "eternia_fallen";
    /** Whether this is only the picture of somebody's body. It is a living thing to the game, but nobody's foe and nothing to push around. */
    public static boolean figure(net.minecraft.world.entity.Entity e) { return e instanceof Mannequin && e.entityTags().contains(MARK); }

    /** The last solid, dry place each player stood on, outside dungeons and menu rooms. */
    private record Place(ResourceKey<Level> dim, Vec3 at) {}
    private static final Map<UUID, Place> SAFE = new HashMap<>();
    /** What was in each slot at the moment of death, until the drops are gathered. */
    private static final Map<ServerPlayer, ItemStack[]> WORN = new WeakHashMap<>();
    /** The figures now in the world, by owner and body. */
    private static final Map<String, Mannequin> FIGURES = new HashMap<>();
    private static final Map<ServerPlayer, Integer> GREET = new WeakHashMap<>(), TOLD = new WeakHashMap<>();

    static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(EventPriority.LOWEST, (LivingDeathEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && real(p)) dying(p); });
        bus.addListener(EventPriority.LOWEST, (LivingDropsEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && real(p)) fall(p, e); });
        bus.addListener((PlayerEvent.PlayerRespawnEvent e) -> { if (!(e.getEntity() instanceof ServerPlayer p) || e.isEndConquered() || bodies(p).isEmpty()) return; var b = list(p).get(0); if (zone(b) == Zones.Zone.SAFE) return; if (Loot.held(p, b) > 0) tell(p, Loot.told(p, b)); else GREET.put(p, 30); });
        // Whoever killed them may be waiting at their bed.
        bus.addListener((PlayerEvent.PlayerRespawnEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && !e.isEndConquered() && eternia.combat.Clash.slain(p) && Zones.of(p) != Zones.Zone.SAFE) { SoulRun.shield(p, WOKEN); tell(p, "**Nobody can hurt you for " + WOKEN / 20 + " seconds.** {-Attack, and it ends.}"); } });
        bus.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && !bodies(p).isEmpty()) tell(p, KEY, "**Your body is still waiting for you.** Press ", " to get it back."); });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) { Loot.left(p); Dogs.gone(p); for (var b : list(p)) hide(p, b); SAFE.remove(p.getUUID()); } });
        bus.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p) tick(p); });
        bus.addListener((EntityJoinLevelEvent e) -> { if (e.loadedFromDisk() && e.getEntity().entityTags().contains(MARK)) e.setCanceled(true); });
        bus.addListener(Fallen::touched);
    }
    private static boolean real(ServerPlayer p) { return !(p instanceof FakePlayer); }

    // ---- the record ------------------------------------------------------------------------------------------------

    static CompoundTag data(ServerPlayer p) {
        CompoundTag all = p.getPersistentData(), kept = all.getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
        all.put(Player.PERSISTED_NBT_TAG, kept);
        CompoundTag mine = kept.getCompoundOrEmpty(KEPT);
        kept.put(KEPT, mine);
        return mine;
    }
    private static ListTag bodies(ServerPlayer p) {
        var d = data(p);
        var l = d.getListOrEmpty("bodies");
        d.put("bodies", l);
        return l;
    }
    /** The bodies of this player, newest first. Each is the saved record itself: changing it changes the save. */
    static List<CompoundTag> list(ServerPlayer p) {
        var out = new ArrayList<CompoundTag>();
        for (Tag t : bodies(p)) if (t instanceof CompoundTag c) out.add(0, c);
        return out;
    }
    static CompoundTag find(ServerPlayer p, int id) { for (var b : list(p)) if (id(b) == id) return b; return null; }
    public static boolean waiting(ServerPlayer p) { return !bodies(p).isEmpty(); }
    static int id(CompoundTag b) { return b.getIntOr("id", 0); }
    static Vec3 at(CompoundTag b) { return new Vec3(b.getDoubleOr("x", 0), b.getDoubleOr("y", 0), b.getDoubleOr("z", 0)); }
    static ServerLevel level(ServerPlayer p, CompoundTag b) { return p.level().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(b.getStringOr("dim", "minecraft:overworld")))); }
    static void place(CompoundTag b, ServerLevel l, Vec3 at) { b.putString("dim", l.dimension().identifier().toString()); b.putDouble("x", at.x); b.putDouble("y", at.y); b.putDouble("z", at.z); }
    /** The Tao still in the body: a third of it is gone with every failed run. */
    static int tao(CompoundTag b) { return b.getIntOr("tao", 0) * Math.max(0, TRIES - b.getIntOr("fails", 0)) / TRIES; }

    static Tag write(ServerPlayer p, ItemStack s) { return ItemStack.CODEC.encodeStart(p.registryAccess().createSerializationContext(NbtOps.INSTANCE), s).getOrThrow(); }
    /** Empty when it can't be read (a mod is missing); such an item is left in the record. */
    static ItemStack read(ServerPlayer p, Tag t) { return t == null ? ItemStack.EMPTY : ItemStack.CODEC.parse(p.registryAccess().createSerializationContext(NbtOps.INSTANCE), t).result().orElse(ItemStack.EMPTY); }
    /** Everything in the body, for the picture and the screen. */
    static List<ItemStack> items(ServerPlayer p, CompoundTag b) {
        var out = new ArrayList<ItemStack>();
        var slots = b.getCompoundOrEmpty("slots");
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) { var s = read(p, slots.get("" + i)); if (!s.isEmpty()) out.add(s); }
        for (Tag t : b.getListOrEmpty("more")) { var s = read(p, t); if (!s.isEmpty()) out.add(s); }
        return out;
    }

    // ---- dying -----------------------------------------------------------------------------------------------------

    static void dying(ServerPlayer p) {
        long now = p.level().getGameTime();
        var d = data(p);
        if (Zones.of(p) != Zones.Zone.SAFE) d.putInt("streak", now - d.getLongOr("last", -MEMORY) < MEMORY ? Math.min(WORST, d.getIntOr("streak", 0) + 1) : 0);
        if (Zones.of(p) != Zones.Zone.SAFE) d.putLong("last", now);
        var inv = p.getInventory();
        var worn = new ItemStack[inv.getContainerSize()];
        for (int i = 0; i < worn.length; i++) worn[i] = inv.getItem(i).copy();
        WORN.put(p, worn);
        tellScreen(p, DeathNet.NO_BODY);   // until there is one
    }
    /** What the line on the death screen goes by. */
    /** For the death screen of somebody who left in the middle of a fight and comes back. */
    public static void gaveUp(ServerPlayer p) { tellScreen(p, DeathNet.GAVE_UP); }
    private static void tellScreen(ServerPlayer p, int zone) { if (p.connection != null) net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new DeathNet.Here(zone)); }
    /** How fast the Reaper is: 0 for a first death, up to {@link #WORST}. */
    static int streak(ServerPlayer p) { var d = data(p); return p.level().getGameTime() - d.getLongOr("last", -MEMORY) < MEMORY ? d.getIntOr("streak", 0) : 0; }
    static void calm(ServerPlayer p) { data(p).putInt("streak", 0); data(p).putLong("last", -MEMORY); }

    private static void fall(ServerPlayer p, LivingDropsEvent e) {
        var worn = WORN.remove(p);
        var drops = new ArrayList<ItemStack>();
        if (worn != null) for (var s : worn) eternia.soulbind.Bonds.unpack(s, eternia.soulbind.Soulbound::is);   // as below, so that a bag is still known by its slot
        for (var i : e.getDrops()) {
            var s = i.getItem().copy();
            for (var x : eternia.soulbind.Bonds.unpack(s, eternia.soulbind.Soulbound::is)) eternia.soulbind.Bonds.keep(p, x, -1);   // packed in a bundle or a box, it still stays
            if (!s.isEmpty() && !stays(p, s, worn)) drops.add(s);
        }
        e.getDrops().clear();
        if (drops.isEmpty()) return;   // nothing carried, or the world keeps inventories: there is no body to fetch
        Loot.claim(p, lay(p, drops, worn, p.getCombatTracker().getDeathMessage().getString()), e.getSource());
    }

    /** Soulbound things don't lie down with the body: they are there again when their owner wakes up. */
    private static boolean stays(ServerPlayer p, ItemStack s, ItemStack[] worn) {
        if (!eternia.soulbind.Soulbound.is(s)) return false;
        int slot = -1;
        for (int i = 0; worn != null && i < worn.length && slot < 0; i++) if (ItemStack.matches(worn[i], s)) { slot = i; worn[i] = ItemStack.EMPTY; }
        eternia.soulbind.Bonds.keep(p, s, slot);
        return true;
    }

    /** Leaves a body holding these items where the player fell, or at the last safe place if that spot is lava, void or a passing dungeon. */
    static CompoundTag lay(ServerPlayer p, List<ItemStack> items, ItemStack[] worn, String how) {
        var b = new CompoundTag();
        var d = data(p);
        int id = d.getIntOr("next", 1);
        d.putInt("next", id + 1);
        b.putInt("id", id);
        b.putString("how", how);
        b.putFloat("yaw", p.getYRot());
        var slots = new CompoundTag(); var more = new ListTag();
        var left = new ArrayList<>(items);
        for (int i = 0; worn != null && i < worn.length; i++) {
            if (worn[i].isEmpty()) continue;
            for (int k = 0; k < left.size(); k++) if (ItemStack.matches(left.get(k), worn[i])) { slots.put("" + i, write(p, left.remove(k))); break; }
        }
        for (var s : left) more.add(write(p, s));
        b.put("slots", slots); b.put("more", more);
        var died = (ServerLevel) p.level();
        var zone = Zones.at(died, p.position());
        b.putInt("tao", zone == Zones.Zone.SAFE ? 0 : PlayerPoints.leaveTao(p, TAO));
        var spot = spot(p, zone == Zones.Zone.DEAD);
        if (spot != null && !spot.dim.equals(died.dimension()) && zone == Zones.Zone.DEAD) zone = Zones.Zone.WILD;   // it fell out of there
        b.putInt("zone", zone.ordinal());
        tellScreen(p, zone.ordinal());
        var run = passing(died.dimension()) ? com.eternia.dungeons.DungeonRuntime.at(p.blockPosition()) : null;
        if (zone == Zones.Zone.DEAD && run != null) {
            b.putString("run", run.id.toString());
            var out = spot(p, false); var door = new CompoundTag();   // remembered now: later the last safe place is where its owner wakes up
            place(door, p.level().getServer().getLevel(out.dim), out.at); b.put("door", door);
        }
        var beast = zone == Zones.Zone.DEAD && run == null ? Zones.beast(died, p.position()) : null;
        if (beast != null) { b.putString("beast", beast.beast()); b.putString("beastId", beast.getUUID().toString()); }
        place(b, spot == null ? (ServerLevel) p.level() : p.level().getServer().getLevel(spot.dim), spot == null ? p.position() : spot.at);
        bodies(p).add(b);
        return b;
    }

    private static boolean passing(ResourceKey<Level> dim) {
        return com.eternia.dungeons.DungeonRuntime.passing(dim) || dim.equals(eternia.creation.WhiteRoom.DIMENSION) || dim.equals(eternia.progress.Sanctum.DIMENSION);
    }
    private static boolean burning(ServerLevel l, BlockPos at) { return l.getFluidState(at).is(FluidTags.LAVA) || l.getFluidState(at.above()).is(FluidTags.LAVA); }

    /** Where the body comes to rest. */
    private static Place spot(ServerPlayer p, boolean stays) {
        var l = (ServerLevel) p.level();
        if (stays || !passing(l.dimension())) {
            var at = p.blockPosition();
            if (l.isInWorldBounds(at) && !l.getFluidState(at).isEmpty() && !burning(l, at)) return new Place(l.dimension(), p.position());   // drifting in the water
            for (int i = 0; i < 48 && l.isInWorldBounds(at.below(i)); i++) {
                var under = at.below(i);
                if (burning(l, under)) break;
                var shape = l.getBlockState(under).getCollisionShape(l, under);
                if (!shape.isEmpty()) return new Place(l.dimension(), new Vec3(p.getX(), i == 0 ? p.getY() : under.getY() + shape.max(net.minecraft.core.Direction.Axis.Y), p.getZ()));
            }
        }
        var safe = SAFE.get(p.getUUID());
        if (safe != null && p.level().getServer().getLevel(safe.dim) != null) return safe;
        var world = p.level().getServer().overworld();
        return new Place(world.dimension(), Vec3.atBottomCenterOf(world.getRespawnData().pos()));
    }

    // ---- every tick ------------------------------------------------------------------------------------------------

    static void tick(ServerPlayer p) {
        SoulRun.tick(p);
        if (p.tickCount % 10 == 0) Zones.look(p);
        Dogs.tick(p);
        if (p.tickCount % 20 == 0) for (var b : list(p)) {
            if (zone(b) == Zones.Zone.SAFE) continue;
            Loot.second(p, b);
            collapse(p, b);
            calmed(p, b);
            var there = level(p, b);
            if (there != null) { if (watched(there, at(b))) show(p, there, b); else hide(p, b); }
        }
        if (!p.isAlive()) return;   // the body lies there already, but its owner still looks at the death screen
        if (GREET.containsKey(p) && !eternia.creation.Creation.pending(p) && GREET.merge(p, -1, Integer::sum) <= 0) { GREET.remove(p); open(p); }
        if (p.tickCount % 5 != 0) return;
        var l = (ServerLevel) p.level();
        if (p.tickCount % 20 == 0 && p.onGround() && !p.isSpectator() && !p.isInLava() && !p.isInWater() && !passing(l.dimension())) SAFE.put(p.getUUID(), new Place(l.dimension(), p.position()));
        if (!waiting(p)) return;
        // Dying in a safe zone costs nothing: whoever wakes up has everything on again.
        if (!p.isSpectator() && !eternia.creation.Creation.pending(p)) for (var b : list(p)) if (zone(b) == Zones.Zone.SAFE) { home(p, b, "You died in a **safe zone**. {+You lost nothing.}"); return; }
        for (var b : list(p)) {
            if (!l.dimension().identifier().toString().equals(b.getStringOr("dim", ""))) continue;
            double far = at(b).distanceTo(p.position());
            if (far < SEEN && far > 3 && p.tickCount % 10 == 0) for (int i = 0; i < 6; i++) l.sendParticles(p, ParticleTypes.SOUL_FIRE_FLAME, true, true, at(b).x, at(b).y + 1 + i * 2.5, at(b).z, 1, .05, .6, .05, .003);
            if (far < TOUCH && !p.isSpectator() && !SoulRun.busy(p)) { take(p, b, "You found your body!"); return; }
        }
    }

    /** The zone the owner died in, which says how the body can be had again. */
    static Zones.Zone zone(CompoundTag b) { return Zones.Zone.of(b.getIntOr("zone", 1)); }
    /** Why nothing can bring the body home now, or null: the killer has the first minute, and there are no shortcuts out of a dead zone. */
    static String stuck(ServerPlayer p, CompoundTag b) {
        return Loot.held(p, b) > 0 ? Loot.told(p, b) : zone(b) == Zones.Zone.DEAD ? "{-Your body lies in a dead zone.} **Walk there**, or let a **friend revive you**." : null;
    }
    /** A dungeon that is over throws out the bodies that lay in it. From then on they are like any other. */
    private static void collapse(ServerPlayer p, CompoundTag b) {
        String id = b.getStringOr("run", "");
        if (id.isEmpty()) return;
        var run = com.eternia.dungeons.DungeonRuntime.byId(UUID.fromString(id));
        if (run != null && run.ready()) return;   // not only when the last of it is cleared away, a minute later: nobody can go in any more
        b.remove("run"); b.putInt("zone", Zones.Zone.WILD.ordinal());
        Loot.close(p, b);
        hide(p, b);
        var door = b.getCompoundOrEmpty("door"); b.remove("door");
        var l = door.isEmpty() ? null : level(p, door);
        var world = p.level().getServer().overworld();
        place(b, l == null ? world : l, l == null ? Vec3.atBottomCenterOf(world.getRespawnData().pos()) : at(door));
        tell(p, KEY, "**The dungeon is gone** and threw out your body. {+You can get it back the easy way now.} Press ", ".");
    }

    /** Only a living beast makes a dead zone. Its owner may still wait on the death screen for a friend, who can revive them until they get up. */
    private static void calmed(ServerPlayer p, CompoundTag b) {
        if (!b.contains("beast") || !p.isAlive()) return;
        var l = level(p, b);
        if (l != null && eternia.mythical.MythicalBeast.lives(l, b.getStringOr("beast", ""), UUID.fromString(b.getStringOr("beastId", "")))) return;
        b.remove("beast"); b.remove("beastId");
        if (l != null && Zones.at(l, at(b)) == Zones.Zone.DEAD) return;   // the place is dangerous without it too
        b.putInt("zone", Zones.Zone.WILD.ordinal());
        tell(p, KEY, "**The beast is gone** from your body. {+You can get it back the easy way now.} Press ", ".");
    }

    /** Whether anybody is close enough to see it: a friend may be the first to get there. */
    private static boolean watched(ServerLevel l, Vec3 at) {
        for (var o : l.players()) if (o.position().distanceToSqr(at) < SEEN * SEEN) return true;
        return false;
    }

    private static String key(ServerPlayer p, CompoundTag b) { return p.getStringUUID() + "/" + id(b); }

    /** Puts the figure in the world, or back to where it belongs. */
    static Mannequin show(ServerPlayer p, ServerLevel l, CompoundTag b) {
        var at = at(b).add(0, .2, 0);   // a sleeping body is drawn half in the ground
        if (!l.isPositionEntityTicking(BlockPos.containing(at))) return null;
        var m = FIGURES.get(key(p, b));
        if (m != null && !m.isRemoved() && m.level() == l) { if (m.position().distanceToSqr(at) > .01) m.snapTo(at.x, at.y, at.z, b.getFloatOr("yaw", 0), 0); return m; }
        m = EntityTypes.MANNEQUIN.create(l, EntitySpawnReason.COMMAND);
        if (m == null) return null;
        var look = new CompoundTag();
        look.putBoolean("hide_description", true); look.putBoolean("immovable", true); look.putBoolean("NoGravity", true); look.putBoolean("Invulnerable", true); look.putBoolean("Silent", true);
        look.putString("pose", "sleeping");
        m.load(TagValueInput.create(ProblemReporter.DISCARDING, p.registryAccess(), look));
        m.setUUID(UUID.randomUUID());
        m.setComponent(DataComponents.PROFILE, ResolvableProfile.createResolved(p.getGameProfile()));
        m.setMainArm(p.getMainArm());
        m.setCustomName(Component.literal(p.getScoreboardName() + "'s body")); m.setCustomNameVisible(true);
        m.setGlowingTag(true);
        var slots = b.getCompoundOrEmpty("slots");
        for (var s : net.minecraft.world.entity.player.Inventory.EQUIPMENT_SLOT_MAPPING.int2ObjectEntrySet())
            if (s.getValue().isArmor() && s.getValue() != net.minecraft.world.entity.EquipmentSlot.BODY) m.setItemSlot(s.getValue(), read(p, slots.get("" + s.getIntKey())));
        eternia.race.RaceLook.copy(p, m);
        m.addTag(MARK);
        m.snapTo(at.x, at.y, at.z, b.getFloatOr("yaw", 0), 0); m.setYHeadRot(b.getFloatOr("yaw", 0));
        FIGURES.put(key(p, b), m);
        l.addFreshEntity(m);
        return m;
    }
    /** For the launch test: why a body may not be seen by this friend. */
    static String figures(ServerPlayer p, ServerLevel l, CompoundTag b, ServerPlayer friend) {
        var m = FIGURES.get(key(p, b)); return (m == null ? "no figure" : "figure gone " + m.isRemoved() + ", known " + (l.getEntity(m.getUUID()) == m)) + ", watched " + watched(l, at(b)) + ", friend listed " + l.players().contains(friend) + ", tick " + p.tickCount + ", zone " + zone(b) + ", still a body " + list(p).contains(b);
    }
    static void hide(ServerPlayer p, CompoundTag b) { var m = FIGURES.remove(key(p, b)); if (m != null) m.discard(); }

    // ---- getting it back -------------------------------------------------------------------------------------------

    /** Gives back everything there is room for, each thing to its own slot if that is free. True when the body is empty and gone. */
    static boolean take(ServerPlayer p, CompoundTag b, String cheer) {
        if (Loot.close(p, b)) return true;
        var inv = p.getInventory();
        var slots = b.getCompoundOrEmpty("slots"); var more = b.getListOrEmpty("more");
        int given = 0;
        for (String k : List.copyOf(slots.keySet())) {
            int i = Integer.parseInt(k);
            var s = read(p, slots.get(k));
            if (s.isEmpty() || i >= inv.getContainerSize() || !inv.getItem(i).isEmpty()) continue;
            inv.setItem(i, s); slots.remove(k); given++;
        }
        for (String k : List.copyOf(slots.keySet())) {
            var s = read(p, slots.get(k));
            if (s.isEmpty()) continue;
            int before = s.getCount(); inv.add(s);
            if (s.getCount() < before) given++;
            if (s.isEmpty()) slots.remove(k); else slots.put(k, write(p, s));
        }
        for (int i = more.size() - 1; i >= 0; i--) {
            var s = read(p, more.get(i));
            if (s.isEmpty()) continue;
            int before = s.getCount(); inv.add(s);
            if (s.getCount() < before) given++;
            if (s.isEmpty()) more.remove(i); else more.set(i, write(p, s));
        }
        p.inventoryMenu.broadcastChanges();
        int tao = tao(b);
        if (b.getIntOr("tao", 0) > 0) {
            PlayerPoints.returnTao(p, tao);
            b.remove("tao");
        }
        int left = slots.size() + more.size();
        var l = (ServerLevel) p.level();
        if (left > 0) {
            if (given > 0 || p.tickCount - TOLD.getOrDefault(p, -100) >= 60) { TOLD.put(p, p.tickCount); tell(p, "{-Your bags are full.} **" + left + " more " + (left == 1 ? "thing is" : "things are") + "** safe in your body. Make room and touch it again."); }
            if (given == 0) return false;
        } else {
            hide(p, b);
            bodies(p).remove(b);
        }
        l.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1, p.getZ(), 40, .4, .8, .4, .25);
        sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, .8f, 1.2f);
        Fun.cheer(p, zone(b) == Zones.Zone.SAFE ? "NO HARM DONE!" : "GOT IT BACK!", cheer + (tao > 0 ? " {+" + tao + " Tao} returned." : ""), 0x7ff0e0);
        eternia.fun.Coach.did(p, "body");
        return left == 0;
    }

    /** An empty body is gone; the Tao in it goes back by itself. */
    static void drop(ServerPlayer p, CompoundTag b) {
        PlayerPoints.returnTao(p, tao(b));
        hide(p, b);
        bodies(p).remove(b);
    }

    /** Brings the body to its owner, wherever they are, and hands everything over. */
    static void home(ServerPlayer p, CompoundTag b, String cheer) {
        if (Loot.close(p, b)) return;
        hide(p, b);
        place(b, (ServerLevel) p.level(), p.position());
        take(p, b, cheer);
    }

    /** A friend who finds the body sends it home. The owner clicking their own picks it up from a little further away. */
    private static void touched(PlayerInteractEvent.EntityInteract e) {
        if (!(e.getEntity() instanceof ServerPlayer by) || !e.getTarget().entityTags().contains(MARK)) return;
        e.setCanceled(true); e.setCancellationResult(InteractionResult.SUCCESS);
        if (e.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND || by.isSpectator() || !by.isAlive()) return;
        for (var p : by.level().getServer().getPlayerList().getPlayers()) for (var b : list(p)) if (FIGURES.get(key(p, b)) == e.getTarget()) { if (!Loot.open(by, p, b) && !eternia.science.SoulJar.fill(by, by.getMainHandItem(), p, id(b)) && !(by != p && zone(b) == Zones.Zone.DEAD && raise(by, p, b))) found(by, p, b); return; }
    }
    static void found(ServerPlayer by, ServerPlayer p, CompoundTag b) {
        if (by == p) { eternia.science.Research.body(p); take(p, b, "You found your body!"); return; }
        if (!p.isAlive() || SoulRun.busy(p) || eternia.creation.Creation.pending(p)) { tell(by, "**" + p.getScoreboardName() + "** is not back on their feet yet. Try again in a moment."); return; }
        if (Loot.held(p, b) > 0) { tell(by, "**" + b.getStringOr("killerName", "?") + "** can loot this body for **" + Loot.held(p, b) + " more seconds**. {+Guard it}, then send it home."); return; }
        home(p, b, "**" + by.getScoreboardName() + "** sent your body home!");
        Fun.cheer(by, "GOOD FRIEND!", "You sent **" + p.getScoreboardName() + "**'s body home.", 0xffdd63);
    }

    // ---- a friend's hand ---------------------------------------------------------------------------------------------

    /** Ticks a friend holds right-click to revive somebody, and how long they are safe afterwards. */
    static final int RAISE = 60, UP = 100;
    private record Hand(UUID owner, int body, int since, int last) {}
    private static final Map<ServerPlayer, Hand> HANDS = new WeakHashMap<>();
    private record Offer(int body, UUID by, long until) {}
    private static final Map<UUID, Offer> OFFERS = new HashMap<>();

    /** One click of a friend who holds the button on a body in a dead zone. Always true. */
    static boolean raise(ServerPlayer by, ServerPlayer p, CompoundTag b) {
        if (Loot.held(p, b) > 0) { tell(by, "**" + b.getStringOr("killerName", "?") + "** can loot this body for **" + Loot.held(p, b) + " more seconds**. {+Guard it}, then revive them."); return true; }
        var h = HANDS.get(by);
        if (h == null || !h.owner.equals(p.getUUID()) || h.body != id(b) || by.tickCount - h.last > 10) h = new Hand(p.getUUID(), id(b), by.tickCount, by.tickCount);
        h = new Hand(h.owner, h.body, h.since, by.tickCount);
        HANDS.put(by, h);
        int done = by.tickCount - h.since;
        if (done < RAISE) {
            by.sendOverlayMessage(Emphasis.CHAT.of("**Hold right-click** to revive **" + p.getScoreboardName() + "**  " + (done < 4 ? "" : "{+" + "|".repeat(done / 4) + "}") + "|".repeat((RAISE - done) / 4)));
            by.level().sendParticles(ParticleTypes.SOUL, at(b).x, at(b).y + .5, at(b).z, 2, .4, .2, .4, .02);
            return true;
        }
        HANDS.remove(by);
        if (!p.isAlive()) {   // still at the death screen: up they get
            p.connection.handleClientCommand(new net.minecraft.network.protocol.game.ServerboundClientCommandPacket(net.minecraft.network.protocol.game.ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
            up(p.connection.player, id(b), by);
            return true;
        }
        OFFERS.put(p.getUUID(), new Offer(id(b), by.getUUID(), p.level().getServer().overworld().getGameTime() + 600));
        Voice.SOUL.say("Somebody calls you back", "**" + by.getScoreboardName() + "** stands over your body. Wake up there, {+with all your things}.").button("STAND UP", "/body standup").to(p);
        sound(p, SoundEvents.PLAYER_LEVELUP, 1, 1.4f);
        tell(by, "**" + p.getScoreboardName() + "** already woke up elsewhere. They have **30 seconds** to say yes.");
        return true;
    }
    private static String up(ServerPlayer p, int body, ServerPlayer by) {
        var b = find(p, body);
        var l = b == null ? null : level(p, b);
        if (l == null) return "Your body is not out there any more.";
        GREET.remove(p);
        p.teleportTo(l, at(b).x, at(b).y, at(b).z, java.util.Set.of(), p.getYRot(), 0, true);
        SoulRun.shield(p, UP);
        take(p, b, "**" + by.getScoreboardName() + "** revived you!");
        Fun.cheer(by, "GOOD FRIEND!", "You revived **" + p.getScoreboardName() + "**.", 0xffdd63);
        return null;
    }
    /** The owner says yes to a friend at their body. Null when it worked, or why not. */
    static String standup(ServerPlayer p) {
        var o = OFFERS.get(p.getUUID());
        var by = o == null ? null : p.level().getServer().getPlayerList().getPlayer(o.by);
        var b = o == null ? null : find(p, o.body);
        if (by == null || b == null || p.level().getServer().overworld().getGameTime() > o.until || !by.isAlive() || by.level() != level(p, b) || by.position().distanceTo(at(b)) > 16) return "Nobody is waiting at your body right now.";
        String no = SoulRun.refusal(p);
        if (no != null) return no;
        OFFERS.remove(p.getUUID());
        return up(p, o.body, by);
    }

    /** A Boomerang Bell: the newest body that can come does so at once. */
    static boolean ring(ServerPlayer p) {
        String no = SoulRun.refusal(p);
        if (no == null && !waiting(p)) no = "**You have no body to call.** {+Keep the bell at home} for when you do.";
        if (no == null) for (var b : list(p)) if (stuck(p, b) == null) {
            p.level().playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.5f, 1.3f);
            home(p, b, "**The bell** called it back.");
            return true;
        }
        tell(p, no == null ? stuck(p, list(p).get(0)) : no);
        return false;
    }

    /** A Soul Jar carried them to somebody: they stand up there with all their things. Null when it worked, or why not. */
    public static String bring(ServerPlayer p, int id, ServerLevel l, Vec3 at, String cheer) {
        var b = find(p, id);
        if (b == null) return "Your body is not out there any more.";
        String no = Loot.held(p, b) > 0 ? Loot.told(p, b) : SoulRun.refusal(p);
        if (no != null) return no;
        p.teleportTo(l, at.x, at.y, at.z, java.util.Set.of(), p.getYRot(), 0, true);
        home(p, b, cheer);
        return null;
    }

    /** A Second Self calls them: they wake up there, with the things of their newest body if there is one. Null when it worked, or why not. */
    public static String wake(ServerPlayer p, ServerLevel l, Vec3 at, String cheer) {
        String no = SoulRun.refusal(p);
        if (no != null) return no;
        GREET.remove(p);
        p.teleportTo(l, at.x, at.y, at.z, java.util.Set.of(), p.getYRot(), 0, true);
        var all = list(p);
        if (!all.isEmpty() && stuck(p, all.get(0)) == null) home(p, all.get(0), cheer); else Fun.cheer(p, "STILL HERE!", cheer, 0x7fe9ff);
        return null;
    }

    // ---- the screen ------------------------------------------------------------------------------------------------

    static String where(ServerPlayer p, CompoundTag b) {
        String dim = b.getStringOr("dim", "");
        return dim.equals(p.level().dimension().identifier().toString()) ? "" : net.minecraft.util.StringUtil.isNullOrEmpty(dim) ? "?" : switch (dim) {
            case "minecraft:overworld" -> "the Overworld"; case "minecraft:the_nether" -> "the Nether"; case "minecraft:the_end" -> "the End"; case "eternia:xenar" -> "the Xenari world";
            default -> words(Identifier.parse(dim).getPath());
        };
    }
    private static String words(String path) { var out = new StringBuilder("the"); for (String w : path.replace('/', '_').split("_")) if (!w.isEmpty() && !w.equals("the")) out.append(' ').append(Character.toUpperCase(w.charAt(0))).append(w.substring(1)); return out.toString(); }

    static void open(ServerPlayer p) {
        var out = new ArrayList<DeathNet.Body>();
        for (var b : list(p)) {
            var items = items(p, b);
            out.add(new DeathNet.Body(id(b), where(p, b), (int) at(b).distanceTo(p.position()), Loot.held(p, b) > 0 ? b.getStringOr("killerName", "?") + " can loot it for " + Loot.held(p, b) + " seconds" : b.getStringOr("how", ""), tao(b), TRIES - b.getIntOr("fails", 0), items.subList(0, Math.min(DeathNet.SHOWN, items.size())), items.size(), zone(b) == Zones.Zone.DEAD, b.contains("run") ? "" : (int) Math.floor(at(b).x) + " " + (int) Math.floor(at(b).y) + " " + (int) Math.floor(at(b).z), Dogs.away(p, b)));
            if (out.size() == DeathNet.MOST) break;
        }
        if (out.isEmpty()) { tell(p, "**You have no body to fetch.** When you die, your items wait safely in your body."); return; }
        if (p.connection != null) PacketDistributor.sendToPlayer(p, new DeathNet.Open(out, (int) Math.min(Integer.MAX_VALUE, Dogs.purse(p)), Dogs.treats(p), streak(p), SoulRun.choosing(p)));
    }

    static final String KEY = "key.eternia.body";
    /** A line with a key in the middle of it. */
    static void tell(ServerPlayer p, String key, String before, String after) { Voice.SOUL.line(before + "<" + key + ">" + after).to(p); }
    static void tell(ServerPlayer p, String text) { Voice.SOUL.line(text).to(p); }
    static void sound(ServerPlayer p, SoundEvent s, float volume, float pitch) { p.level().playSound(null, p.getX(), p.getY(), p.getZ(), s, SoundSource.PLAYERS, volume, pitch); }
}
