package eternia.text;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.level.storage.LevelResource;

/** Client only: keeps the last messages of this world, also after the game is closed. {@link MessageScreen} shows them. */
final class MessageLog {
    private MessageLog() {}
    static final int KEPT = 300;
    static final class Entry {
        final MessageNet.Message message; long time; int times; Messages.Card card;
        Entry(MessageNet.Message message, long time, int times) { this.message = message; this.time = time; this.times = times; }
    }
    /** Oldest first. */
    static final List<Entry> ALL = new ArrayList<>();
    /** When the page was last closed: what came later is new. */
    static long seen;
    private static Path file;
    private static RegistryOps<com.google.gson.JsonElement> ops;
    private static boolean changed;
    private static int ticks;

    static void add(MessageNet.Message m) {
        long now = System.currentTimeMillis();
        changed = true;
        if (!ALL.isEmpty()) {
            var last = ALL.getLast(); var l = last.message;
            if (l.voice() == m.voice() && l.title().equals(m.title()) && l.sender().equals(m.sender()) && l.text().equals(m.text())) { last.times++; last.time = now; last.card = null; return; }
        }
        ALL.add(new Entry(m, now, 1));
        if (ALL.size() > KEPT) ALL.removeFirst();
    }

    /** A world of your own keeps them in its own folder, so they go when it goes. For a server they are kept by its address. */
    static void open() {
        ALL.clear(); changed = false; file = null; seen = System.currentTimeMillis();
        var mc = Minecraft.getInstance();
        if (mc.getConnection() == null) return;
        ops = mc.getConnection().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        if (mc.getSingleplayerServer() != null) file = mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).resolve("eternia_messages.json");
        else if (mc.getCurrentServer() != null) file = mc.gameDirectory.toPath().resolve("eternia/messages/" + mc.getCurrentServer().ip.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9.-]", "_") + ".json");
        if (file == null || !Files.exists(file)) return;
        try {
            for (var e : JsonParser.parseString(Files.readString(file)).getAsJsonArray()) {
                var o = e.getAsJsonObject();
                int voice = -1;
                for (var v : Voice.values()) if (v.name().equals(o.get("voice").getAsString())) voice = v.ordinal();
                var text = ComponentSerialization.CODEC.parse(ops, o.get("text")).result();
                if (voice >= 0 && text.isPresent()) ALL.add(new Entry(new MessageNet.Message(voice, o.get("sender").getAsString(), o.get("title").getAsString(), text.get(), o.get("face").getAsString()), o.get("time").getAsLong(), o.get("times").getAsInt()));
            }
        } catch (Exception broken) { ALL.clear(); com.mojang.logging.LogUtils.getLogger().warn("Eternia: the old messages in {} could not be read", file, broken); }
    }
    static void close() { save(); ALL.clear(); file = null; }
    /** Once a minute, so that a crash costs little. */
    static void tick() { if (++ticks % 1200 == 0) save(); }

    private static void save() {
        if (file == null || !changed) return;
        changed = false;
        var out = new JsonArray();
        for (var e : ALL) {
            var text = ComponentSerialization.CODEC.encodeStart(ops, e.message.text()).result();
            if (text.isEmpty()) continue;
            var o = new JsonObject(); var m = e.message;
            o.addProperty("time", e.time); o.addProperty("times", e.times); o.addProperty("voice", Voice.values()[m.voice()].name()); o.addProperty("sender", m.sender()); o.addProperty("title", m.title()); o.addProperty("face", m.face()); o.add("text", text.get());
            out.add(o);
        }
        try { Files.createDirectories(file.getParent()); Files.writeString(file, out.toString()); }
        catch (java.io.IOException full) { com.mojang.logging.LogUtils.getLogger().warn("Eternia: the messages could not be saved to {}", file, full); }
    }
}
