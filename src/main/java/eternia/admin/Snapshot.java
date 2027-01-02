package eternia.admin;

import com.eternia.glory.GloryInventory;
import eternia.artisans.PlayerPoints;
import eternia.mythic.Mythic;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.neoforge.attachment.AttachmentHolder;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** A whole character at one moment: items, experience, race, powers, health and place. Can be put back later. */
public final class Snapshot {
    private Snapshot() {}

    public static CompoundTag take(ServerPlayer p) {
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
        return t;
    }

    private static ItemStack[] items(ServerPlayer p, CompoundTag t) {
        var ops = p.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var items = new ItemStack[p.getInventory().getContainerSize()];
        for (int i = 0; i < items.length; i++) {
            var s = t.getCompoundOrEmpty("items").get("" + i);
            items[i] = s == null ? ItemStack.EMPTY : ItemStack.CODEC.parse(ops, s).getOrThrow();
        }
        return items;
    }
    private static void experience(ServerPlayer p, CompoundTag t) { p.setExperienceLevels(t.getIntOr("level", 0)); p.experienceProgress = t.getFloatOr("xp", 0); p.totalExperience = t.getIntOr("xpTotal", 0); }

    /** Only what they carried and their experience. */
    static void items(ServerPlayer p, CompoundTag t, boolean andExperience) {
        var items = items(p, t);
        GloryInventory.restore(p, items);
        p.containerMenu.setCarried(ItemStack.EMPTY);
        if (andExperience) experience(p, t);
    }

    /** Everything. {@code place} also puts them where they were, in the game mode they had. */
    public static void put(ServerPlayer p, CompoundTag t, boolean place) {
        // Read everything that can fail before anything changes.
        var items = items(p, t);
        var in = new CompoundTag();
        in.put(AttachmentHolder.ATTACHMENTS_NBT_KEY, t.getCompoundOrEmpty("attached"));
        var holder = new Marker(EntityTypes.MARKER, p.level());
        holder.load(TagValueInput.create(ProblemReporter.DISCARDING, p.registryAccess(), in));

        p.stopRiding();
        if (place && dungeon(p.level().dimension().identifier())) com.eternia.dungeons.DungeonRuntime.rescue(p);
        letGo(p);
        GloryInventory.restore(p, items);
        p.containerMenu.setCarried(ItemStack.EMPTY);
        swap(PlayerPoints.journal(p), t.getCompoundOrEmpty("journal"));
        swap(p.getPersistentData(), t.getCompoundOrEmpty("marks"));
        for (AttachmentType<?> type : NeoForgeRegistries.ATTACHMENT_TYPES) move(holder, p, type);
        PlayerPoints.save(p);
        p.removeAllEffects();
        eternia.race.PlaytestRace.look(p);
        eternia.world.Exposure.set(p, eternia.world.Exposure.level(p));
        p.setHealth(Math.clamp(t.getFloatOr("health", 20), 1, p.getMaxHealth()));
        p.getFoodData().setFoodLevel(t.getIntOr("food", 20)); p.getFoodData().setSaturation(t.getFloatOr("saturation", 5));
        experience(p, t);
        if (place) {
            p.setGameMode(GameType.byName(t.getStringOr("mode", "survival")));
            go(p, t);
        }
        eternia.progress.Progress.recharged(p);
    }

    /** Moves a player to the place in this tag. A dungeon may be gone by now, so nobody is put back inside one. */
    static boolean go(ServerPlayer p, CompoundTag t) {
        var dim = Identifier.parse(t.getStringOr("dim", "minecraft:overworld"));
        var to = p.level().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, dim));
        if (to == null || dungeon(dim)) return false;
        p.stopRiding();
        p.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        p.fallDistance = 0;
        p.teleportTo(to, t.getDoubleOr("x", 0), t.getDoubleOr("y", 80), t.getDoubleOr("z", 0), java.util.Set.of(), t.getFloatOr("yaw", 0), t.getFloatOr("pitch", 0), true);
        return true;
    }
    static boolean dungeon(Identifier dim) { return dim.getNamespace().equals("eternia_dungeons") || dim.getPath().contains("dungeon"); }

    /** Lets go of everything an ability holds in the world: shadows, contracts, bodies, flags. */
    public static void letGo(ServerPlayer p) {
        eternia.unique.Uniques.leave(p);
        if (Mythic.held(p) != null) Mythic.grant(p, null);
    }

    /** Full health, food, Stamina, Mana and Tao; no effects, and every skill ready. */
    public static void heal(ServerPlayer p) {
        p.removeAllEffects();
        eternia.world.Exposure.set(p, 0);
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20); p.getFoodData().setSaturation(20);
        p.clearFire(); p.setTicksFrozen(0); p.setAirSupply(p.getMaxAirSupply());
        PlayerPoints.fill(p);
        PlayerPoints.restoreTao(p, 1);
        Mythic.rested(p);
        eternia.progress.Progress.recharged(p);
    }


    /** Makes a live tag hold exactly what another one holds. */
    private static void swap(CompoundTag live, CompoundTag want) {
        for (String k : List.copyOf(live.keySet())) live.remove(k);
        live.merge(want.copy());
    }
    private static <T> void move(Marker from, ServerPlayer to, AttachmentType<T> type) {
        if (from.hasData(type)) to.setData(type, from.getData(type));
        else if (to.hasData(type)) to.removeData(type);
    }
}
