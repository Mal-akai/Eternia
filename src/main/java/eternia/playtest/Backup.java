package eternia.playtest;

import com.eternia.glory.GloryInventory;
import eternia.artisans.PlayerPoints;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.neoforge.attachment.AttachmentHolder;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Who may use the playtest menu, and each tester's character from before the tests. Saved with the world. */
final class Backup extends SavedData {
    private static final SavedDataType<Backup> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia", "playtest"),
        Backup::new, CompoundTag.CODEC.xmap(Backup::new, b -> b.data), null);
    private final CompoundTag data;
    private Backup() { this(new CompoundTag()); }
    private Backup(CompoundTag data) { this.data = data.copy(); }
    static Backup of(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(TYPE); }

    private CompoundTag part(String name) { if (!data.contains(name)) data.put(name, new CompoundTag()); return data.getCompoundOrEmpty(name); }

    boolean tester(UUID id) { return part("testers").contains(id.toString()); }
    void tester(UUID id, boolean on) {
        if (on) part("testers").putBoolean(id.toString(), true); else part("testers").remove(id.toString());
        setDirty();
    }

    boolean has(ServerPlayer p) { return part("saved").contains(p.getStringUUID()); }

    void save(ServerPlayer p) {
        var t = new CompoundTag();
        var ops = p.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var items = new CompoundTag();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (!s.isEmpty()) items.put("" + i, ItemStack.CODEC.encodeStart(ops, s).getOrThrow());
        }
        t.put("items", items);
        t.put("journal", PlayerPoints.journal(p).copy());
        t.put("marks", p.getPersistentData().copy());
        var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, p.registryAccess());
        p.serializeAttachments(out);
        t.put("attached", out.buildResult());
        t.putFloat("health", p.getHealth());
        t.putInt("food", p.getFoodData().getFoodLevel());
        t.putFloat("saturation", p.getFoodData().getSaturationLevel());
        t.putInt("level", p.experienceLevel); t.putFloat("xp", p.experienceProgress); t.putInt("xpTotal", p.totalExperience);
        t.putString("mode", p.gameMode.getGameModeForPlayer().getName());
        t.putString("dim", p.level().dimension().identifier().toString());
        t.putDouble("x", p.getX()); t.putDouble("y", p.getY()); t.putDouble("z", p.getZ());
        t.putFloat("yaw", p.getYRot()); t.putFloat("pitch", p.getXRot());
        part("saved").put(p.getStringUUID(), t);
        setDirty();
    }

    /** Puts the saved character back and forgets the save, so the next test saves again. False if there is none. */
    boolean restore(ServerPlayer p) {
        if (!has(p)) return false;
        var t = part("saved").getCompoundOrEmpty(p.getStringUUID()).copy();
        // Read everything that can fail before anything changes.
        var ops = p.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var items = new ItemStack[p.getInventory().getContainerSize()];
        for (int i = 0; i < items.length; i++) {
            var s = t.getCompoundOrEmpty("items").get("" + i);
            items[i] = s == null ? ItemStack.EMPTY : ItemStack.CODEC.parse(ops, s).getOrThrow();
        }
        var in = new CompoundTag();
        in.put(AttachmentHolder.ATTACHMENTS_NBT_KEY, t.getCompoundOrEmpty("attached"));
        var holder = new Marker(EntityTypes.MARKER, p.level());
        holder.load(TagValueInput.create(ProblemReporter.DISCARDING, p.registryAccess(), in));

        p.stopRiding();
        if (dungeon(p.level().dimension().identifier())) com.eternia.dungeons.DungeonRuntime.rescue(p);
        Playtest.letGo(p);
        GloryInventory.restore(p, items);
        p.containerMenu.setCarried(ItemStack.EMPTY);
        swap(PlayerPoints.journal(p), t.getCompoundOrEmpty("journal"), Set.of());
        swap(p.getPersistentData(), t.getCompoundOrEmpty("marks"), Set.of());
        for (AttachmentType<?> type : NeoForgeRegistries.ATTACHMENT_TYPES) move(holder, p, type);
        PlayerPoints.save(p);
        p.removeAllEffects();
        eternia.race.PlaytestRace.look(p);
        eternia.world.Exposure.set(p, eternia.world.Exposure.level(p));
        p.setHealth(Math.clamp(t.getFloatOr("health", 20), 1, p.getMaxHealth()));
        p.getFoodData().setFoodLevel(t.getIntOr("food", 20)); p.getFoodData().setSaturation(t.getFloatOr("saturation", 5));
        p.setExperienceLevels(t.getIntOr("level", 0)); p.experienceProgress = t.getFloatOr("xp", 0); p.totalExperience = t.getIntOr("xpTotal", 0);
        p.setGameMode(GameType.byName(t.getStringOr("mode", "survival")));
        var dim = Identifier.parse(t.getStringOr("dim", "minecraft:overworld"));
        var to = p.level().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, dim));
        // A dungeon may be gone by now, so nobody is put back inside one.
        if (to != null && !dungeon(dim)) {
            p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            p.fallDistance = 0;
            p.teleportTo(to, t.getDoubleOr("x", 0), t.getDoubleOr("y", 80), t.getDoubleOr("z", 0), Set.of(), t.getFloatOr("yaw", 0), t.getFloatOr("pitch", 0), true);
        }
        eternia.progress.Progress.recharged(p);
        part("saved").remove(p.getStringUUID());
        setDirty();
        return true;
    }

    private static boolean dungeon(Identifier dim) { return dim.getNamespace().equals("eternia_dungeons") || dim.getPath().contains("dungeon"); }

    /** Makes a live tag hold exactly what another one holds. */
    static void swap(CompoundTag live, CompoundTag want, Set<String> keep) {
        for (String k : List.copyOf(live.keySet())) if (!keep.contains(k)) live.remove(k);
        live.merge(want.copy());
    }

    private static <T> void move(Marker from, ServerPlayer to, AttachmentType<T> type) {
        if (from.hasData(type)) to.setData(type, from.getData(type));
        else if (to.hasData(type)) to.removeData(type);
    }
}
