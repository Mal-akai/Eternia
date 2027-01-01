package eternia.maker;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Everything the people who run a server made in the admin panel: their characters, quests and special items. Kept with the
 * world, by number. The tags that are handed out are live: change one, then call {@link #setDirty}. What is in them: docs/STORY_TOOLS.md.
 */
public final class Made extends SavedData {
    private static final SavedDataType<Made> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia", "made"),
        Made::new, CompoundTag.CODEC.xmap(Made::new, m -> m.data), null);
    public static final String PEOPLE = "people", QUESTS = "quests", THINGS = "things";
    /** What a step can ask for. */
    public static final List<String> KINDS = List.of("talk", "bring", "fight", "go", "search");
    public static final int ONCE = 0, DAILY = 1, ALWAYS = 2;

    final CompoundTag data;
    private Made() { this(new CompoundTag()); }
    private Made(CompoundTag data) { this.data = data.copy(); }
    public static Made of(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(TYPE); }

    private CompoundTag part(String name) { if (!data.contains(name)) data.put(name, new CompoundTag()); return data.getCompoundOrEmpty(name); }
    /** The numbers of everything of this kind, oldest first. */
    public List<String> ids(String kind) { var all = new ArrayList<>(part(kind).keySet()); all.sort(java.util.Comparator.comparingInt(Integer::parseInt)); return all; }
    /** One of them, or null. */
    public CompoundTag get(String kind, String id) { return part(kind).contains(id) ? part(kind).getCompoundOrEmpty(id) : null; }
    public CompoundTag person(String id) { return get(PEOPLE, id); }
    public CompoundTag quest(String id) { return get(QUESTS, id); }
    public CompoundTag thing(String id) { return get(THINGS, id); }
    public String add(String kind, CompoundTag t) { String id = "" + number(); part(kind).put(id, t); setDirty(); return id; }
    public void remove(String kind, String id) { part(kind).remove(id); setDirty(); }
    /** A number nothing else has. */
    public int number() { int n = data.getIntOr("next", 1); data.putInt("next", n + 1); setDirty(); return n; }

    /** A list inside a tag, made if it is not there. */
    public static ListTag list(CompoundTag in, String key) { if (!in.contains(key)) in.put(key, new ListTag()); return in.getListOrEmpty(key); }
    public static List<CompoundTag> tags(CompoundTag in, String key) { var out = new ArrayList<CompoundTag>(); for (Tag t : in.getListOrEmpty(key)) if (t instanceof CompoundTag c) out.add(c); return out; }
    public static List<String> words(CompoundTag in, String key) { var out = new ArrayList<String>(); for (Tag t : in.getListOrEmpty(key)) if (t instanceof StringTag s) out.add(s.value()); return out; }
    public static List<CompoundTag> steps(CompoundTag quest) { return tags(quest, "steps"); }
    /** The place of the step with this number, or -1. Steps keep their number when others are put in before them. */
    public static int find(List<CompoundTag> steps, int id) { for (int i = 0; i < steps.size(); i++) if (steps.get(i).getIntOr("id", 0) == id) return i; return -1; }

    // ---- items ----

    public static CompoundTag write(MinecraftServer s, ItemStack stack) { return (CompoundTag) ItemStack.CODEC.encodeStart(s.registryAccess().createSerializationContext(NbtOps.INSTANCE), stack).getOrThrow(); }
    public static ItemStack read(MinecraftServer s, CompoundTag in, String key) { return in.contains(key) ? read(s, in.getCompoundOrEmpty(key)) : ItemStack.EMPTY; }
    public static ItemStack read(MinecraftServer s, CompoundTag t) { return t.contains("thing") ? Things.make(s, t.getStringOr("thing", ""), t.getIntOr("count", 1)) : ItemStack.CODEC.parse(s.registryAccess().createSerializationContext(NbtOps.INSTANCE), t).result().orElse(ItemStack.EMPTY); }
    /** Whether this is what was asked for. A name of its own has to match too: the lost crown is not just any golden helmet. */
    public static boolean fits(ItemStack want, ItemStack have) {
        String special = Things.id(want); if (!special.isEmpty()) return special.equals(Things.id(have));
        return !want.isEmpty() && want.is(have.getItem()) && java.util.Objects.equals(want.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME), have.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME));
    }

    // ---- places ----

    /** Writes down where somebody stands and looks. */
    public static void place(CompoundTag t, ServerPlayer p) { t.putString("dim", p.level().dimension().identifier().toString()); t.putDouble("x", p.getX()); t.putDouble("y", p.getY()); t.putDouble("z", p.getZ()); t.putFloat("yaw", p.getYRot()); }
    public static boolean placed(CompoundTag t) { return t.contains("dim"); }
    public static ServerLevel level(MinecraftServer s, CompoundTag t) { return Identifier.tryParse(t.getStringOr("dim", "minecraft:overworld")) instanceof Identifier id ? s.getLevel(ResourceKey.create(Registries.DIMENSION, id)) : null; }
    public static net.minecraft.world.phys.Vec3 at(CompoundTag t) { return new net.minecraft.world.phys.Vec3(t.getDoubleOr("x", 0), t.getDoubleOr("y", 0), t.getDoubleOr("z", 0)); }
    public static BlockPos block(CompoundTag t) { return BlockPos.containing(at(t)); }

    // ---- creatures ----

    /** Every creature that can be fought: Eternia's own first, then the monsters of Minecraft and whatever else is installed. */
    public static List<EntityType<?>> foes() {
        var own = new ArrayList<EntityType<?>>(); eternia.creature.Creatures.BEASTS.values().forEach(b -> own.add(b.get()));
        var rest = BuiltInRegistries.ENTITY_TYPE.stream().filter(t -> t.getCategory() == MobCategory.MONSTER && !own.contains(t) && !key(t).equals("minecraft:ender_dragon") && !key(t).equals("minecraft:giant") && !key(t).equals("minecraft:illusioner")).toList();
        var out = new ArrayList<EntityType<?>>(own); out.sort(java.util.Comparator.comparing(Made::named)); var more = new ArrayList<EntityType<?>>(rest); more.sort(java.util.Comparator.comparing(Made::named)); out.addAll(more);
        return out;
    }
    public static String key(EntityType<?> t) { return BuiltInRegistries.ENTITY_TYPE.getKey(t).toString(); }
    public static String named(EntityType<?> t) { return t.getDescription().getString(); }
    public static EntityType<?> foe(String id) { return Identifier.tryParse(id) instanceof Identifier k && BuiltInRegistries.ENTITY_TYPE.containsKey(k) ? BuiltInRegistries.ENTITY_TYPE.getValue(k) : null; }

    /** What a quest still needs before players can do it, in words, or null. */
    public String missing(CompoundTag quest) {
        var steps = steps(quest); if (steps.isEmpty()) return "It has no steps yet.";
        for (int i = 0; i < steps.size(); i++) { String m = lacks(steps.get(i)); if (m != null) return "Step " + (i + 1) + " needs " + m + "."; }
        return null;
    }
    /** What one step still needs, or null. */
    public String lacks(CompoundTag s) {
        String kind = s.getStringOr("kind", "");
        if ((kind.equals("talk") || kind.equals("bring")) && person(s.getStringOr("who", "")) == null) return "a character";
        if (kind.equals("bring") && (!s.contains("want") || s.getCompoundOrEmpty("want").contains("thing") && thing(s.getCompoundOrEmpty("want").getStringOr("thing", "")) == null)) return "the item to bring";
        if (kind.equals("fight") && foe(s.getStringOr("foe", "")) == null) return "a creature";
        if ((kind.equals("go") || kind.equals("search")) && !placed(s)) return "a place";
        return null;
    }
    /** What the player reads: the maker's words, or plain ones from what the step asks for. */
    public String goal(MinecraftServer server, CompoundTag s) {
        String own = s.getStringOr("goal", ""); if (!own.isEmpty()) return own;
        var who = person(s.getStringOr("who", "")); String name = who == null ? "?" : who.getStringOr("name", "?"); int n = s.getIntOr("count", 1);
        return switch (s.getStringOr("kind", "")) {
            case "talk" -> "Talk to **" + name + "**.";
            case "bring" -> "Bring **" + n + " " + read(server, s, "want").getHoverName().getString() + "** to **" + name + "**.";
            case "fight" -> "Defeat **" + n + " x " + (foe(s.getStringOr("foe", "")) instanceof EntityType<?> t ? named(t) : "?") + "**.";
            case "go" -> "Go to the place.";
            default -> "Something is hidden. Find the spot and hold **sneak**.";
        };
    }
    /** Cleans up what somebody typed: one line, no colour codes, not too long. */
    public static String tidy(String text, int most) { String s = text.replaceAll("[\\p{Cntrl}§]+", " ").strip(); return s.length() > most ? s.substring(0, most).strip() : s; }
    static String big(String s) { return s.isEmpty() ? s : s.substring(0, 1).toUpperCase(Locale.ROOT) + s.substring(1); }
}
