package eternia.artisans;

import net.minecraft.server.level.ServerPlayer;

/**
 * Public bridge to a player's Word in the soul journal, for the Word power system. Stages: 0 latent (hidden),
 * 1 True Soul (revealed), 2 Enlightened. The journal's stage only ever rises here; admin commands may set it.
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
    public static int capacity(ServerPlayer p) { return Tao.capacity(Meditation.journal(p).getIntOr("tao", 0)); }

    /** The meaning line from the Word registry. */
    public static String meaning(String key) {
        var w = WordRegistry.DATA.words().get(key);
        return w == null ? "" : w.meaning();
    }
}
