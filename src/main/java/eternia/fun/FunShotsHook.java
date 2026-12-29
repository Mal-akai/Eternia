package eternia.fun;

/** Client only: presses the Gobbler's button for the screenshot script. */
public final class FunShotsHook {
    private FunShotsHook() {}
    /** Server side: which tips count as done. */
    public static String done(net.minecraft.server.level.ServerPlayer p) { return Fun.data(p).getCompoundOrEmpty("tips").toString(); }
    public static void pull() { if (net.minecraft.client.Minecraft.getInstance().gui.screen() instanceof GobblerScreen g) g.pull(); }
}
