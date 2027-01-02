package eternia.text;

import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * Who a message comes from (GOD/Noxys, 31 Dec 2026: "they need to feel like real messages not someone or something typing
 * to you in chat"). Each voice has its own frame, crest, sound and way of talking, and none of them uses the chat: the
 * message slides in at the side of the screen, and the chat keeps a copy for whoever opens it. How each one talks, and
 * when to use which: docs/MESSAGES.md. The art is drawn by tools/message_art.py.
 * <pre>Voice.GUILD.say("Quest paid", "**1 silver** and {+2 Guild points}.").to(player);</pre>
 */
public enum Voice {
    /** The system that runs the world. Short, exact, a little proud. Levels, skills, gifts, rules. */
    SYSTEMUS("Systemus", "system", 0x66d6dc, 0xe6fffb, false),
    /** A letter from the Adventurers' Guild, brought by raven. Quests, ranks, ravens, dogs. */
    GUILD("The Adventurers' Guild", "guild", 0x8a2a1c, 0x4a2414, true),
    /** The page of a book being written about the player. Chapters and what to do next. */
    STORY("Your story", "story", 0x8a5a1c, 0x3a2416, true),
    /** Somebody speaking, with their face. Use {@link Say#by}. */
    FOLK("", "folk", 0x8a4b00, 0x3a2416, true),
    /** A herald of a city, in velvet and gold. Arrivals, honours, houses, settlements. */
    CITY("The herald", "city", 0xeac27c, 0xfff2c8, false),
    /** The player's own body and soul, told as a feeling. Blood, hunger, possession, souls. */
    SOUL("Within you", "soul", 0xb79ae6, 0xf0e4ff, false),
    /** Something is about to hurt. Few words: what, and what to do. */
    DANGER("Danger", "danger", 0xff8a5a, 0xffd9b0, false),
    /** A merchant's ledger. Coins, satchels, prizes, trades. */
    COIN("Treasury", "coin", 0xd3a654, 0xfff2c8, false),
    /** An instrument reading. Research, machines, radiation. */
    SCIENCE("Instrument", "science", 0x7ed8b8, 0xe2fff2, false),
    /** The people who run the server. */
    STAFF("Server staff", "staff", 0x8fd0da, 0xf2fbff, false),
    /** The world itself. No frame: words over the sky, for everybody who can see it. */
    WORLD("", "omen", 0xf0d08a, 0xfff6e0, false);

    public final String sender, art;
    final int color, title;
    final boolean paper;
    Voice(String sender, String art, int color, int title, boolean paper) { this.sender = sender; this.art = art; this.color = color; this.title = title; this.paper = paper; }

    private static final Pattern KEY = Pattern.compile("<(key\\.[\\w.]+)>"), HEAD = Pattern.compile("^(?:\\*\\*|\\{[+-])?(.+?)[.:!?]+(?:\\*\\*|})?(?:\\s+|$)");
    /** The longest first sentence that still makes a title. */
    private static final int SHORT = 56;

    /** Dark ink for paper, bright ink for the rest. <code>&lt;key.eternia.character&gt;</code> becomes the key the reader has on it. */
    public MutableComponent ink(String line) {
        String text = grammar(line);
        var marks = paper ? Emphasis.PAPER : Emphasis.CHAT;
        var m = KEY.matcher(text);
        var out = Component.empty();
        int at = 0;
        while (m.find()) { out.append(marks.of(text.substring(at, m.start()))).append(Component.keybind(m.group(1)).withStyle(s -> s.withBold(true).withColor(paper ? 0x8a4b00 : 0xffce71))); at = m.end(); }
        return out.append(marks.of(text.substring(at)));
    }
    private static final Pattern AN = Pattern.compile("\\b([Aa]) (?=(?:\\*\\*|\\{[+-])?(?:[AEIOaeio]|Un(?!i))(?!ne\\b|nce\\b|r\\b|nd\\b))"), FIRST = Pattern.compile("^(?:\\*\\*|\\{[+-])?\\p{Ll}");
    /** Names are put into sentences everywhere: "a Epic Satchel" reads like a machine, so the article is made to fit here. */
    static String grammar(String text) { return AN.matcher(text).replaceAll("$1n "); }
    private static String capital(String text) { return FIRST.matcher(text).replaceFirst(m -> m.group().toUpperCase(java.util.Locale.ROOT)); }

    /** For a text that comes in one piece: a short first sentence becomes the title. */
    public Say line(String text) {
        var m = HEAD.matcher(text);
        if (m.find()) {
            String whole = m.group().strip(), head = whole.replaceAll("\\*\\*|\\{[+-]|}", "");
            // Cut only where no mark is left open on either side.
            boolean shut = whole.split("\\*\\*", -1).length % 2 == 1 && whole.chars().filter(c -> c == '{').count() == whole.chars().filter(c -> c == '}').count();
            if (shut && head.length() <= SHORT) return say(head.replaceAll("(?<!\\.)[.:]$", ""), capital(text.substring(m.end()).strip()));
        }
        return say("", text);
    }
    /** {@code title} says it all for somebody who reads nothing else. {@code text} may use the Emphasis marks. */
    public Say say(String title, String text) { return new Say(this, sender, grammar(title), ink(text), ""); }
    public Say say(String title, Component text) { return new Say(this, sender, title, text, ""); }

    /** An answer the reader can give: a button under the message, and a key for the first two. */
    public static Component button(String label, String command) {
        return Component.literal("[" + label + "]").withStyle(s -> s.withBold(true).withColor(0x6fe08a).withClickEvent(new ClickEvent.RunCommand(command)));
    }

    /** A message on its way. {@code face} is a picture instead of the crest, see {@link #by} and {@link #icon}. */
    public record Say(Voice voice, String sender, String title, Component text, String face) {
        /** Somebody's name over it instead of the voice's own. */
        public Say from(String name) { return new Say(voice, name, title, text, face); }
        /** Spoken by somebody: their name and their face. */
        public Say by(Entity who) { return new Say(voice, who instanceof ServerPlayer p ? p.getScoreboardName() : who.getName().getString(), title, text, face(who)); }
        /** The picture of an item, by its id. */
        public Say icon(net.minecraft.world.item.ItemStack item) { return new Say(voice, sender, title, text, item.isEmpty() ? "" : "item:" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item.getItem())); }
        /** Another crest than the voice's own: one of the crest_*.png. */
        public Say crest(String name) { return new Say(voice, sender, title, text, "crest:" + name); }
        public Say button(String label, String command) { return new Say(voice, sender, title, Component.empty().append(text).append(" ").append(Voice.button(label, command)), face); }

        public void to(ServerPlayer p) { MessageNet.send(p, this); }
        public void to(List<ServerPlayer> all) { all.forEach(this::to); }
        public void to(List<ServerPlayer> all, Predicate<ServerPlayer> who) { for (var p : all) if (who.test(p)) to(p); }
        /** Everybody on the server. */
        public void toAll(MinecraftServer server) { to(server.getPlayerList().getPlayers()); }

        private static String face(Entity who) {
            if (who instanceof eternia.folk.Citizen c) return "look:" + c.face();
            return who instanceof ServerPlayer p ? "player:" + p.getStringUUID() : "";
        }
    }
}
