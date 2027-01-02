package eternia.race;

import com.mojang.brigadier.arguments.StringArgumentType;
import eternia.text.Emphasis;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * The births a choice of the White Room can give, with their chances, and which of them this world has switched off
 * (GOD/Noxys, 2 Jan 2027: "make extra races cause ill probably remove some"). {@code /races off wyvern} takes a birth off
 * the wheel; the chances of the rest always add up to 100. Whoever already is one stays one.
 */
public final class Births {
    private Births() {}
    /** One birth: its id, and its chance out of 100 while nothing is switched off. */
    public record Birth(String id, String title, int weight) {}

    /** The births of each choice. The first is the common one: it takes whatever the others leave, unless its weight says otherwise. */
    private static final Map<String, List<Birth>> ALL = new LinkedHashMap<>();
    static {
        ALL.put("human", java.util.Arrays.stream(HumanKind.values()).map(k -> new Birth(k.id(), k.title(), k.weight)).toList());
        // No common birth here: a weight on the first one makes all of them share the wheel.
        ALL.put(BeastKind.RACE, java.util.Arrays.stream(BeastKind.values()).map(k -> new Birth(k.id(), k.title, 1)).toList());
        ALL.put("dragon", java.util.Arrays.stream(DragonKind.values()).map(k -> new Birth(k == DragonKind.PLAIN ? "half-dragon" : k.id(), k.title, k.weight)).toList());
    }
    /** Switched off in this world. Clients hold a copy for the wheel. */
    private static volatile Set<String> off = Set.of();

    /** Every birth of a choice that can come up, with its chance. Always adds up to 100. */
    public static Map<String, Integer> chances(String kind) { return chances(ALL.get(kind), off); }
    static Map<String, Integer> chances(List<Birth> all, Collection<String> off) {
        var out = new LinkedHashMap<String, Integer>();
        var common = all.getFirst();
        var on = all.stream().skip(1).filter(b -> !off.contains(b.id)).toList();
        if (common.weight == 0) {   // a common birth fills up the rest
            out.put(common.id, 100 - on.stream().mapToInt(Birth::weight).sum());
            for (var b : on) out.put(b.id, b.weight);
            return out;
        }
        var left = new ArrayList<Birth>(on);
        if (!off.contains(common.id) || on.isEmpty()) left.addFirst(common);
        int total = left.stream().mapToInt(Birth::weight).sum(), given = 0, sum = 0;
        for (var b : left) { sum += b.weight; int to = Math.round(100f * sum / total); out.put(b.id, to - given); given = to; }
        return out;
    }
    static String roll(String kind, RandomSource r) { return at(chances(kind), r.nextInt(100)); }
    static String at(Map<String, Integer> chances, int n) {
        for (var e : chances.entrySet()) if ((n -= e.getValue()) < 0) return e.getKey();
        throw new IllegalStateException("chances below 100: " + chances);
    }
    /** The odds in words, for the White Room and the reroll page. Equal chances share one number. */
    static String odds(String kind) {
        var by = new LinkedHashMap<Integer, List<String>>();
        for (var e : chances(kind).entrySet()) by.computeIfAbsent(e.getValue(), k -> new ArrayList<>()).add(title(kind, e.getKey()).toLowerCase(java.util.Locale.ROOT));
        return String.join(", ", by.entrySet().stream().map(e -> "**" + e.getKey() + "%** " + (e.getValue().size() > 1 ? "each: " : "") + String.join(", ", e.getValue())).toList());
    }
    static String title(String kind, String id) { return ALL.get(kind).stream().filter(b -> b.id.equals(id)).findFirst().orElseThrow().title; }

    // ---- switching -----------------------------------------------------------------------------------------------

    private static final class Saved extends SavedData {
        private static final SavedDataType<Saved> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath("eternia", "races_off"),
            Saved::new, CompoundTag.CODEC.xmap(Saved::new, s -> s.data), null);
        private final CompoundTag data;
        private Saved() { this(new CompoundTag()); }
        private Saved(CompoundTag data) { this.data = data.copy(); }
        static Saved of(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(TYPE); }
    }

    public record Sync(List<String> off) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "races_off"));
        @Override public Type<Sync> type() { return TYPE; }
        static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).cast(), Sync::off, Sync::new);
    }

    public static void register(IEventBus bus) {
        bus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").playToClient(Sync.TYPE, Sync.CODEC, (m, c) -> off = Set.copyOf(m.off)));
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> off = Set.copyOf(Saved.of(e.getServer()).data.keySet()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) PacketDistributor.sendToPlayer(p, new Sync(List.copyOf(off))); });
        NeoForge.EVENT_BUS.addListener(Births::commands);
    }

    private static List<String> ids() { return ALL.values().stream().flatMap(l -> l.stream().filter(b -> b.weight > 0)).map(Birth::id).toList(); }

    /** Takes a birth off the wheel or puts it back. False for a name that is no birth, or one that is always there. */
    static boolean set(MinecraftServer s, String id, boolean on) {
        if (!ids().contains(id)) return false;
        var saved = Saved.of(s);
        if (on) saved.data.remove(id); else saved.data.putBoolean(id, true);
        saved.setDirty();
        off = Set.copyOf(saved.data.keySet());
        PacketDistributor.sendToAllPlayers(new Sync(List.copyOf(off)));
        return true;
    }

    private static void commands(RegisterCommandsEvent e) {
        var root = Commands.literal("races").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(c -> {
            for (String kind : ALL.keySet()) say(c.getSource(), "**" + Lineage.species(kind) + ":** " + odds(kind));
            say(c.getSource(), off.isEmpty() ? "Every race is on. Switch one off: **/races off <race>**" : "{-Off:} " + String.join(", ", new TreeSet<>(off)) + ". Bring one back: **/races on <race>**");
            return 1;
        });
        for (boolean on : new boolean[] {true, false}) root.then(Commands.literal(on ? "on" : "off").then(Commands.argument("race", StringArgumentType.word())
            .suggests((c, b) -> SharedSuggestionProvider.suggest(ids().stream().filter(x -> off.contains(x) == on), b))
            .executes(c -> {
                String id = StringArgumentType.getString(c, "race");
                boolean done = set(c.getSource().getServer(), id, on);
                say(c.getSource(), !done ? "{-There is no race called " + id + " that can be switched.}" : on ? "**" + id + "** is {+back on the wheel}." : "**" + id + "** is {-off the wheel}. The chances of the others went up. Players who are one stay one.");
                return done ? 1 : 0;
            })));
        e.getDispatcher().register(root);
    }
    private static void say(CommandSourceStack s, String text) { s.sendSuccess(() -> Emphasis.CHAT.of(text), false); }
}
