package eternia.folk;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Server → client: the book of the Crown: who rules, what they promised, and the election if there is one. */
public record CrownSync(boolean open, String ruler, String next, String stage, boolean canVote, String voted, int undecided, List<Row> who, List<String> gives, List<String> past) implements CustomPacketPayload {
    /** Someone who stands: what they promise, and how many of a hundred people in the city would choose them today. */
    public record Row(String id, String name, String promises, int share) {}
    public static final Type<CrownSync> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "crown_sync"));
    @Override public Type<CrownSync> type() { return TYPE; }
    static final StreamCodec<RegistryFriendlyByteBuf, CrownSync> CODEC = StreamCodec.of((b, s) -> {
        b.writeBoolean(s.open); b.writeBoolean(s.canVote); b.writeVarInt(s.undecided);
        for (String x : new String[] {s.ruler, s.next, s.stage, s.voted}) b.writeUtf(x);
        b.writeVarInt(s.who.size()); for (var r : s.who) { b.writeUtf(r.id); b.writeUtf(r.name); b.writeUtf(r.promises); b.writeVarInt(r.share); }
        for (var all : List.of(s.gives, s.past)) { b.writeVarInt(all.size()); all.forEach(b::writeUtf); }
    }, b -> {
        boolean open = b.readBoolean(), can = b.readBoolean(); int undecided = b.readVarInt(); var t = new String[4]; for (int i = 0; i < 4; i++) t[i] = b.readUtf();
        var who = new ArrayList<Row>(); for (int i = b.readVarInt(); i > 0; i--) who.add(new Row(b.readUtf(), b.readUtf(), b.readUtf(), b.readVarInt()));
        var gives = new ArrayList<String>(); for (int i = b.readVarInt(); i > 0; i--) gives.add(b.readUtf());
        var past = new ArrayList<String>(); for (int i = b.readVarInt(); i > 0; i--) past.add(b.readUtf());
        return new CrownSync(open, t[0], t[1], t[2], can, t[3], undecided, who, gives, past);
    });

    static void send(ServerPlayer p, boolean open) {
        if (p.connection == null) return;
        var s = p.level().getServer(); var l = s.overworld();
        if (!eternia.city.Capital.ready(l) || !eternia.city.Capital.modern(l)) { p.sendSystemMessage(eternia.text.Emphasis.CHAT.of(Civic.next(p))); return; }
        boolean voting = Crown.voting(s); var rows = new ArrayList<Row>(); int undecided = 0;
        if (voting) {
            var c = Crown.count(s, false); int all = Math.max(1, c.all()); undecided = Math.round(100f * c.open() / all);
            for (var who : Crown.candidates(s)) {
                String id = who.getStringOr("id", "");
                rows.add(new Row(id, who.getStringOr("name", "?"), String.join(", ", List.of(who.getStringOr("causes", "").split(",")).stream().map(x -> Crown.CAUSES.get(x).name()).toList()), Math.round(100f * c.votes().get(id) / all)));
            }
            rows.sort((a, b) -> b.share - a.share);
        }
        String stage = !voting ? "" : (Crown.runoff(s) ? "Second ballot" : "Election") + ", ends in " + Crown.span(Crown.stageLeft(s));
        String next = voting ? !Civic.citizen(p) ? "Only **citizens** vote. Swear the oath with **Oswin Vale** in the palace."
                : Crown.candidate(p) != null ? "**You're standing!** Ask people in Veyr for their vote" + (Crown.candidate(p).getIntOr("debated", 0) < 3 ? ", and debate with **Vera Fairweather**." : ".")
                : Crown.voted(p).isEmpty() ? "**Click a name to vote.** You can change it until the end." : "{+You have voted.} You can change it until the end."
            : Crown.rules(p) ? Crown.petitioned(s) ? "{+Today's petition is decided.}" : "**A petition waits for you.** Talk to **Oswin Vale**."
            : Crown.termLeft(s) > 0 ? "The next election can start in **" + Crown.span(Crown.termLeft(s)) + "**."
            : Crown.worthy(p) ? "{+You may stand for election!} Talk to **Vera Fairweather** in the palace." : "With **" + Crown.STAND + " Merit** you can stand for election. You have **" + Civic.merit(p) + "**.";
        PacketDistributor.sendToPlayer(p, new CrownSync(open, Crown.ruler(s).isEmpty() ? "Nobody rules Veyr" : Crown.named(s), next, stage, voting && Civic.citizen(p), Crown.voted(p), undecided, rows,
            Crown.promises(s).stream().map(id -> "**" + Crown.CAUSES.get(id).name() + ":** " + Houses.ALL.get(id).gives(0)).toList(), Crown.of(s).getListOrEmpty("past").stream().map(x -> x.asString().orElse("")).toList()));
    }

    /** Server → client: whose head the crown is on, a player's UUID or anything else. */
    public record Head(String ruler) implements CustomPacketPayload {
        public static final Type<Head> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "crown_head"));
        @Override public Type<Head> type() { return TYPE; }
        static final StreamCodec<RegistryFriendlyByteBuf, Head> CODEC = StreamCodec.of((b, s) -> b.writeUtf(s.ruler), b -> new Head(b.readUtf()));
    }
    /** Client → server: a vote for this candidate, or "" to see the page. */
    public record Vote(String id) implements CustomPacketPayload {
        public static final Type<Vote> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "crown_vote"));
        @Override public Type<Vote> type() { return TYPE; }
        static final StreamCodec<RegistryFriendlyByteBuf, Vote> CODEC = StreamCodec.of((b, s) -> b.writeUtf(s.id, 64), b -> new Vote(b.readUtf(64)));
    }
    static void vote(ServerPlayer p, String id) { if (!id.isEmpty()) Crown.vote(p, id); send(p, true); }
}
