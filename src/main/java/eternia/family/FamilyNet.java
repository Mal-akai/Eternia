package eternia.family;

import eternia.family.Kin.Person;
import eternia.family.Kin.Stage;
import eternia.look.Gene;
import eternia.look.Trait;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** What the Family page of the Codex shows. Its buttons are commands, so the server checks each of them. */
public final class FamilyNet {
    private FamilyNet() {}
    /** {@code sure}: has to be clicked twice. */
    public record Button(String label, String command, boolean sure) {}
    /** Somebody on the page. {@code growth} is how much of the way to being grown up is behind them, or -1. */
    public record Row(int id, String name, String who, long face, String about, int[] scores, int growth, List<Button> buttons) {}
    public record View(boolean open, List<Row> rows, List<Tree.Leaf> tree) implements CustomPacketPayload {
        public static final Type<View> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "family_view"));
        @Override public Type<View> type() { return TYPE; }
        static final StreamCodec<RegistryFriendlyByteBuf, View> CODEC = StreamCodec.of((b, v) -> {
            b.writeBoolean(v.open); b.writeVarInt(v.rows.size());
            for (var r : v.rows) { b.writeVarInt(r.id); b.writeUtf(r.name); b.writeUtf(r.who); b.writeLong(r.face); b.writeUtf(r.about); b.writeVarIntArray(r.scores); b.writeVarInt(r.growth + 1); b.writeVarInt(r.buttons.size()); for (var x : r.buttons) { b.writeUtf(x.label); b.writeUtf(x.command); b.writeBoolean(x.sure); } }
            b.writeVarInt(v.tree.size()); for (var c : v.tree) { b.writeVarInt(c.id()); b.writeUtf(c.name()); b.writeUtf(c.who()); b.writeLong(c.face()); b.writeVarInt(c.mum()); b.writeVarInt(c.dad()); b.writeVarInt(c.spouse()); b.writeBoolean(c.gone()); }
        }, b -> {
            boolean open = b.readBoolean(); var rows = new ArrayList<Row>();
            for (int i = b.readVarInt(); i > 0; i--) {
                int id = b.readVarInt(); String name = b.readUtf(), who = b.readUtf(); long face = b.readLong(); String about = b.readUtf(); int[] scores = b.readVarIntArray(6); int growth = b.readVarInt() - 1; var buttons = new ArrayList<Button>();
                for (int n = b.readVarInt(); n > 0; n--) buttons.add(new Button(b.readUtf(), b.readUtf(), b.readBoolean()));
                rows.add(new Row(id, name, who, face, about, scores, growth, buttons));
            }
            var tree = new ArrayList<Tree.Leaf>(); for (int i = b.readVarInt(); i > 0; i--) tree.add(new Tree.Leaf(b.readVarInt(), b.readUtf(), b.readUtf(), b.readLong(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readBoolean()));
            return new View(open, rows, tree);
        });
    }
    /** The page was opened or closed. */
    public record Ask(boolean watching) implements CustomPacketPayload {
        public static final Type<Ask> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "family_ask"));
        @Override public Type<Ask> type() { return TYPE; }
        static final StreamCodec<RegistryFriendlyByteBuf, Ask> CODEC = StreamCodec.of((b, a) -> b.writeBoolean(a.watching), b -> new Ask(b.readBoolean()));
    }
    private static final Set<UUID> WATCHING = new HashSet<>();

    static void register(IEventBus bus) {
        bus.addListener((RegisterPayloadHandlersEvent e) -> {
            var r = e.registrar("1");
            r.playToClient(View.TYPE, View.CODEC, (m, c) -> eternia.codex.FamilyPanel.receive(m));
            r.playToServer(Ask.TYPE, Ask.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) { if (m.watching()) { WATCHING.add(p.getUUID()); refresh(p); } else WATCHING.remove(p.getUUID()); } });
        });
    }
    static void open(ServerPlayer p) { WATCHING.add(p.getUUID()); send(p, true); }
    static void refresh(ServerPlayer p) { if (WATCHING.contains(p.getUUID())) send(p, false); }
    private static void send(ServerPlayer p, boolean open) { if (p.connection != null) PacketDistributor.sendToPlayer(p, new View(open, rows(p), Tree.leaves(p))); }

    static List<Row> rows(ServerPlayer p) {
        var s = p.level().getServer(); var k = Kin.of(s); var me = Kin.me(p); var out = new ArrayList<Row>(); var heirs = Heirs.heirs(k, me); var spouse = k.spouse(me);
        var mine = new ArrayList<Button>(); mine.add(new Button("My looks", "mirror", false));
        if (spouse != null) { mine.add(new Button("Have a child", "family child", false)); mine.add(new Button("Separate", "family part", true)); }
        mine.add(new Button("End my story", "family end", false));
        out.add(new Row(me.id, me.name, "You", eternia.look.Self.of(p).look() < 0 ? -1 : me.face(), about(k, me) + (heirs.isEmpty() ? "\n{-No child could carry on yet.} Lost for good is lost." : "\nIf this character is ever **gone for good**, you play on as **" + heirs.getFirst().name + "**."), me.scores, -1, mine));
        for (var c : k.coming) if (c.mum() == me.id || c.dad() == me.id) out.add(new Row(0, "A child", "on the way", -1, "The raven comes in about **" + Math.max(1, (c.at() - s.overworld().getGameTime()) / 1200) + " minutes**.", new int[0], -1, List.of()));
        if (spouse == null) out.add(new Row(0, "Nobody yet", "your spouse", -1, "**How to marry**\n1. Find somebody of a **village**, or of a city who **lives alone**, such as a shopkeeper. **Sneak and right-click** to talk. Talk every day until you are **friends**.\n2. Ask them for **a walk** once a day. Find out what they like.\n3. After **" + Family.DATES + " good walks**, as **dear friends**, ask them. You need **1 gold ingot and 1 diamond**.\n\nAnother player: **/family propose** and their name. A child without a spouse: ask a **healer**.", new int[0], -1, List.of()));
        else out.add(row(s, k, me, spouse, heirs));
        var all = new ArrayList<>(k.all.values().stream().filter(c -> c != me && c != spouse && !me.child(c.id) && k.close(me, c)).toList());
        all.sort(java.util.Comparator.comparing((Person c) -> !(c.child(me.id) || spouse != null && c.child(spouse.id))).thenComparing(c -> -c.age));
        for (var c : all) out.add(row(s, k, me, c, heirs));
        for (int id : new int[] {me.mum, me.dad}) if (k.get(id) instanceof Person x) out.add(x.gone ? new Row(x.id, x.name, "your parent, gone", x.face(), about(k, x), x.scores, -1, List.of()) : row(s, k, me, x, heirs));
        return out;
    }
    /** A player who wears their own skin is shown with it: -2 and below names the player. */
    static long skin(net.minecraft.server.MinecraftServer s, Person c) { var q = c.player == null ? null : s.getPlayerList().getPlayer(c.player); return q != null && eternia.look.Self.of(q).look() < 0 ? -2L - q.getId() : c.face(); }
    private static Row row(net.minecraft.server.MinecraftServer s, Kin k, Person me, Person c, List<Person> heirs) {
        var b = new ArrayList<Button>();
        if (c.player == null && !c.gone) {
            if (c.trip.isEmpty()) b.add(new Button(c.own ? "Come and visit" : "Call here", "family call " + c.id, false));
            if (heirs.contains(c) && heirs.getFirst() != c) b.add(new Button("Make heir", "family heir " + c.id, false));
        }
        String doing = c.gone ? "Gone." : c.player != null ? "Played by **" + c.account + "**." : !c.trip.isEmpty() ? "On a journey to **" + Work.Trip.of(c.trip).place + "**, back in **" + Math.max(1, (c.back - s.overworld().getGameTime()) / 1200) + " min**." : c.own ? "Lives **a life of their own**" + (k.spouse(c) != null && c.spouse != me.id ? " with **" + k.spouse(c).name + "**" : "") + "."
            : c.rest > s.overworld().getGameTime() ? "{-Resting after a fight.}" : switch (c.job) { case "follow" -> "With " + (me.player != null && me.player.equals(c.boss) ? "**you**" : "the family") + "."; case "farm" -> "Looks after **the fields**."; case "chop" -> "Chops **wood** and plants new trees."; case "fish" -> "Goes **fishing**."; case "cook" -> "Cooks at **the fire**."; case "guard" -> "Guards **the house**."; default -> "At **home**."; };
        boolean small = c.player == null && !c.grown();
        return new Row(c.id, c.name, !heirs.isEmpty() && heirs.getFirst() == c ? "your heir, " + c.stage().after() : FamilyTalk.relation(k, me, c).toLowerCase(java.util.Locale.ROOT), skin(s, c), doing + (c.player == null && !c.gone && !c.own ? " Feels **" + Mood.of(c.mood).word + "**" + (c.why.isEmpty() ? "" : ": \"" + c.why + ".\"") + "\nClose to you: **" + c.heart + "%**" : "") + (k.get(c.twin) instanceof Person t ? "\nTwin of **" + t.first() + "**." : "") + "\n" + about(k, c) + (small ? "\n**Grown up in " + Math.max(1, Math.ceilDiv(Stage.ADULT.day * (long) Kin.DAY - c.age, Kin.DAY)) + " days** that you are here." : ""), c.scores, small ? (int) (100 * c.age / (Stage.ADULT.day * (long) Kin.DAY)) : -1, b);
    }
    private static String about(Kin k, Person c) {
        var genes = Gene.list(c.genes); String race = Kin.race(c);
        return "**" + Character.toUpperCase(race.charAt(0)) + race.substring(1) + "**" + (c.player == null && !c.gone ? ", " + eternia.folk.Relatives.temper(c.temper).toLowerCase(java.util.Locale.ROOT) : "")
            + "\nTraits: **" + Trait.names(c.traits) + "**" + (genes.isEmpty() ? "" : "\nGenes: " + String.join(", ", genes.stream().map(g -> "{+" + g.title + "} (" + g.rarity.label() + ")").toList()));
    }
}
