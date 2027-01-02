package eternia.admin;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** What the admin panel's two sides tell each other. */
public final class PanelNet {
    private PanelNet() {}
    static final String KEY = "key.eternia.admin";
    /** Asks for a second click; closes the panel; opens the chat with the command typed in; a heading, not a button; opens a box to write in, and the command ends with what was written. */
    static final int CONFIRM = 1, CLOSE = 2, TYPE = 4, HEAD = 8, WRITE = 16;
    /** Colours of the small text at the end of a row. */
    static final int PLAIN = 0, GOOD = 1, BAD = 2;

    /** A button: what it says, what stands at its end, what it does, and the command behind it. For WRITE also what is written there now, and how much fits. */
    public record Row(String name, String end, int tone, String hint, String command, int flags, String text, int most) {
        public Row(String name, String end, int tone, String hint, String command, int flags) { this(name, end, tone, hint, command, flags, "", 0); }
    }
    /** A page of the panel. {@code figure} is an entity to show beside the list, or -1. {@code tab} is the one on the left that is lit; {@code open} false only refreshes a panel that is open. */
    public record Show(boolean open, String page, int tab, List<Integer> counts, String title, String about, List<Row> rows, Component notice, int figure) implements CustomPacketPayload {
        static final Type<Show> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "admin_show"));
        @Override public Type<Show> type() { return TYPE; }
        static final StreamCodec<RegistryFriendlyByteBuf, Show> CODEC = StreamCodec.of((b, s) -> {
            b.writeBoolean(s.open); b.writeUtf(s.page); b.writeVarInt(s.tab); b.writeVarInt(s.counts.size()); s.counts.forEach(b::writeVarInt); b.writeUtf(s.title); b.writeUtf(s.about); b.writeVarInt(s.rows.size());
            for (var r : s.rows) { b.writeUtf(r.name); b.writeUtf(r.end); b.writeByte(r.tone); b.writeUtf(r.hint); b.writeUtf(r.command); b.writeByte(r.flags); b.writeUtf(r.text); b.writeVarInt(r.most); }
            ComponentSerialization.STREAM_CODEC.encode(b, s.notice); b.writeVarInt(s.figure + 1);
        }, b -> {
            boolean open = b.readBoolean(); String page = b.readUtf(); int tab = b.readVarInt(); var counts = new ArrayList<Integer>(); for (int i = b.readVarInt(); i > 0; i--) counts.add(b.readVarInt());
            String title = b.readUtf(), about = b.readUtf(); var rows = new ArrayList<Row>();
            for (int i = b.readVarInt(); i > 0; i--) rows.add(new Row(b.readUtf(), b.readUtf(), b.readByte(), b.readUtf(), b.readUtf(), b.readByte(), b.readUtf(), b.readVarInt()));
            return new Show(open, page, tab, counts, title, about, rows, ComponentSerialization.STREAM_CODEC.decode(b), b.readVarInt() - 1);
        });
    }
    /** A click. The command runs with the clicker's own rights, exactly as if they had typed it; then {@code page} is shown again. */
    public record Press(String page, String command) implements CustomPacketPayload {
        static final Type<Press> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "admin_press"));
        @Override public Type<Press> type() { return TYPE; }
        static final StreamCodec<RegistryFriendlyByteBuf, Press> CODEC = StreamCodec.of((b, p) -> { b.writeUtf(p.page); b.writeUtf(p.command); }, b -> new Press(b.readUtf(), b.readUtf()));
    }
}
