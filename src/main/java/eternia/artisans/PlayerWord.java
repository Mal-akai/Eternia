package eternia.artisans;

import net.minecraft.server.level.ServerPlayer;

/**
 * Public bridge to a player's Word in the soul journal, for the Word power system. Stages: 0 latent (hidden),
 * 1 Awakened (revealed), 2 Attuned. The journal's stage only ever rises here; admin commands may set it.
 */
public final class PlayerWord {
    private PlayerWord() {}

    /** The player's Word key (assigned if they have none yet), e.g. "PUSH". */
    public static String key(ServerPlayer p) { return Soul.of(p).name(); }

    public static int stage(ServerPlayer p) { return WordRegistry.Stage.read(Meditation.journal(p)).ordinal(); }

    /** Raises the stage; never lowers it. Returns true if it changed. */
    public static boolean raise(ServerPlayer p, int stage) {
        var d = Meditation.journal(p);
        var now = WordRegistry.Stage.read(d);
        var next = WordRegistry.Stage.values()[Math.clamp(stage, 0, 2)];
        if (next.ordinal() <= now.ordinal()) return false;
        d.putString("wordStage", next.name());
        Meditation.get(p).setDirty();
        Energy.sync(p);
        return true;
    }

    /** Maximum Tao (soul capacity), which decides awakening. */
    public static int capacity(ServerPlayer p) { return Tao.max(Meditation.journal(p)); }

    /**
     * Rolls a different Word for this soul (character creation rerolls only). Keeps every Word unique in the world:
     * the current Word and every Word held by anyone else are excluded.
     */
    public static String reroll(ServerPlayer p) {
        var db = Meditation.get(p); var d = Meditation.journal(p);
        var taken = new java.util.HashSet<>(db.claimedWords());
        taken.add(key(p));
        d.remove("word"); d.remove("wordKnown");
        var s = Soul.assign(d, taken);
        db.setDirty();
        return s.name();
    }

    /** Words that other souls in this world hold. */
    public static java.util.Set<String> takenByOthers(ServerPlayer p) {
        var taken = new java.util.HashSet<>(Meditation.get(p).claimedWords());
        taken.remove(key(p));
        return taken;
    }
    public static boolean rollable(String word) { for (var s : Soul.values()) if (s.name().equals(word)) return true; return false; }

    /** Character creation only: the soul's hidden Word follows the ability it rolled. */
    public static void become(ServerPlayer p, String word) {
        var d = Meditation.journal(p);
        d.putString("word", word); d.remove("wordKnown");
        Meditation.get(p).setDirty();
    }

    /** The player's Word key without assigning one ("" if they have none yet). */
    public static String held(ServerPlayer p) { var s = Soul.read(Meditation.journal(p)); return s == null ? "" : s.name(); }

    /** The Word's affinity from the Word registry ("" if none). */
    public static String affinity(String key) {
        var w = WordRegistry.DATA.words().get(key);
        return w == null ? "" : w.affinity();
    }

    /** The meaning line from the Word registry. */
    public static String meaning(String key) {
        var w = WordRegistry.DATA.words().get(key);
        return w == null ? "" : w.meaning();
    }

    /** Marks the Word as known to its holder (Noxys: revealed at 100 Tao once the seal lifts). True the first time. */
    public static boolean markKnown(ServerPlayer p) {
        var d = Meditation.journal(p);
        if (d.getBooleanOr("wordKnown", false)) return false;
        d.putBoolean("wordKnown", true); Meditation.get(p).setDirty(); return true;
    }
}
