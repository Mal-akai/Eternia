package eternia.progress;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server → client: what the player owns, has slotted and has recharging. */
public record ProgressSync(int free, List<String> nodes, List<String> slots, List<Integer> cooldownLeft, List<Integer> cooldownTotal,
                           int stamina, int mana, int tao, boolean monarch,
                           String word, int wordStage, int wordLeft, int wordTotal, int wordSelected,
                           List<String> skills, boolean sealed, int soulPeak, boolean systemus, int preset,
                           String pack, int mastery, Map<String, Integer> skillMastery, boolean human, String race, List<Integer> might) implements CustomPacketPayload {
    public static final Type<ProgressSync> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "progress_sync"));
    @Override public Type<ProgressSync> type() { return TYPE; }

    /** Strings are never null on the wire (a null would drop the connection) and may be long. */
    static final int MAX = 262144;
    private static void strings(RegistryFriendlyByteBuf b, List<String> l) { b.writeVarInt(l.size()); for (String s : l) b.writeUtf(s == null ? "" : s, MAX); }
    private static List<String> strings(RegistryFriendlyByteBuf b) { int n = b.readVarInt(); var l = new ArrayList<String>(n); for (int i = 0; i < n; i++) l.add(b.readUtf(MAX)); return l; }
    private static void ints(RegistryFriendlyByteBuf b, List<Integer> l) { b.writeVarInt(l.size()); for (int i : l) b.writeVarInt(i); }
    private static List<Integer> ints(RegistryFriendlyByteBuf b) { int n = b.readVarInt(); var l = new ArrayList<Integer>(n); for (int i = 0; i < n; i++) l.add(b.readVarInt()); return l; }

    private static void counts(RegistryFriendlyByteBuf b, Map<String, Integer> m) { b.writeVarInt(m.size()); m.forEach((k, v) -> { b.writeUtf(k, MAX); b.writeVarInt(v); }); }
    private static Map<String, Integer> counts(RegistryFriendlyByteBuf b) { int n = b.readVarInt(); var m = new LinkedHashMap<String, Integer>(); for (int i = 0; i < n; i++) m.put(b.readUtf(MAX), b.readVarInt()); return m; }

    public static final StreamCodec<RegistryFriendlyByteBuf, ProgressSync> CODEC = StreamCodec.of(
        (b, s) -> { b.writeVarInt(s.free); strings(b, s.nodes); strings(b, s.slots); ints(b, s.cooldownLeft); ints(b, s.cooldownTotal);
                    b.writeVarInt(s.stamina); b.writeVarInt(s.mana); b.writeVarInt(s.tao); b.writeBoolean(s.monarch);
                    b.writeUtf(s.word == null ? "" : s.word, MAX); b.writeVarInt(s.wordStage); b.writeVarInt(s.wordLeft); b.writeVarInt(s.wordTotal); b.writeVarInt(s.wordSelected + 1);
                    strings(b, s.skills); b.writeBoolean(s.sealed); b.writeVarInt(s.soulPeak); b.writeBoolean(s.systemus); b.writeVarInt(s.preset);
                    b.writeUtf(s.pack == null ? "" : s.pack, MAX); b.writeVarInt(s.mastery);
                    counts(b, s.skillMastery); b.writeBoolean(s.human); b.writeUtf(s.race, MAX); ints(b, s.might); },
        b -> new ProgressSync(b.readVarInt(), strings(b), strings(b), ints(b), ints(b), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readBoolean(),
            b.readUtf(MAX), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt() - 1,
            strings(b), b.readBoolean(), b.readVarInt(), b.readBoolean(), b.readVarInt(), b.readUtf(MAX), b.readVarInt(),
            counts(b), b.readBoolean(), b.readUtf(MAX), ints(b)));
}
