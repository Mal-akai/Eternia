package eternia.playtest;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** What the playtest menu's two sides tell each other. */
final class TestMessages {
    private TestMessages() {}

    /** Server to client: open the menu with these pages, or (no pages) only show what the last button did. */
    record Show(List<TestMenu.Page> pages, Component notice) implements CustomPacketPayload {
        static final Type<Show> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "playtest_show"));
        @Override public Type<Show> type() { return TYPE; }
        static final StreamCodec<RegistryFriendlyByteBuf, Show> CODEC = StreamCodec.of((b, s) -> {
            ComponentSerialization.STREAM_CODEC.encode(b, s.notice);
            b.writeVarInt(s.pages.size());
            for (var page : s.pages) {
                b.writeUtf(page.name()); b.writeUtf(page.about()); b.writeVarInt(page.entries().size());
                for (var e : page.entries()) { ComponentSerialization.STREAM_CODEC.encode(b, e.name()); b.writeUtf(e.hint()); b.writeUtf(e.command()); b.writeByte(e.flags()); }
            }
        }, b -> {
            var notice = ComponentSerialization.STREAM_CODEC.decode(b);
            var pages = new ArrayList<TestMenu.Page>();
            for (int i = b.readVarInt(); i > 0; i--) {
                String name = b.readUtf(), about = b.readUtf();
                var entries = new ArrayList<TestMenu.Entry>();
                for (int k = b.readVarInt(); k > 0; k--) entries.add(new TestMenu.Entry(ComponentSerialization.STREAM_CODEC.decode(b), b.readUtf(), b.readUtf(), b.readByte()));
                pages.add(new TestMenu.Page(name, about, entries));
            }
            return new Show(pages, notice);
        });
    }

    /** Client to server: this button, named by its command. The server only runs commands that are on the menu. */
    record Press(String command) implements CustomPacketPayload {
        static final Type<Press> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "playtest_press"));
        @Override public Type<Press> type() { return TYPE; }
        static final StreamCodec<RegistryFriendlyByteBuf, Press> CODEC = StreamCodec.of((b, a) -> b.writeUtf(a.command), b -> new Press(b.readUtf()));
    }
}
