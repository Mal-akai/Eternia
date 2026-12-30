package eternia.artisans;

import net.minecraft.client.gui.screens.Screen;

/** Public bridge so the Eternia Codex can host the character view (anatomy, stats, resistances) as a section. */
public final class CharacterPanel {
    private CharacterPanel() {}

    /** Implemented by a screen that hosts the character view. */
    public interface Host {
        Screen character();
        void character(Screen screen);
    }

    /** Asks the server for the character data; the reply is delivered to the open {@link Host}. */
    public static void request(int tab) {
        net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Signal(42, tab, 0, 0, 0, 0, 0, 0));
    }

    /** Current Tao, Tao maximum and ambient values the HUD already received. */
    public static int tao() { return RuneScreen.tao; }
    /** Launch-test hook. */
    public static String testState() { return CharacterScreen.testState(); }
    public static int taoMax() { return RuneScreen.max; }
    public static int stamina() { return RuneScreen.stamina; }
    public static int staminaMax() { return RuneScreen.staminaMax; }
    public static int mana() { return RuneScreen.mana; }
    public static int manaMax() { return RuneScreen.manaMax; }
    public static boolean monarch() { return (RuneScreen.flags & 1) != 0; }
    public static boolean ascended() { return (RuneScreen.flags & 8) != 0; }
    public static int freeRanks() { return RuneScreen.freeRanks; }
    /** Launch test: the open enchanting table's line for this enchantment and the points of its pattern, on screen. */
    public static double[][] enchantingPath(String key) {
        return net.minecraft.client.Minecraft.getInstance().gui.screen() instanceof EnchantingScreen s ? s.path(key) : new double[0][];
    }
}
