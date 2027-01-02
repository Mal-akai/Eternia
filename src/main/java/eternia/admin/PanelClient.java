package eternia.admin;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client only: the key (it does nothing for someone who is no operator) and what the server sends. */
public final class PanelClient {
    private PanelClient() {}
    static final KeyMapping OPEN = new KeyMapping(PanelNet.KEY, InputConstants.KEY_I, eternia.codex.Keys.CATEGORY);

    static void install(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent e) -> e.register(OPEN));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            var mc = Minecraft.getInstance();
            while (OPEN.consumeClick()) if (mc.player != null && mc.gui.screen() == null
                && mc.player.connection.getCommands().getRoot().getChild("admin") != null) mc.player.connection.sendCommand("admin");
        });
    }
    static void receive(PanelNet.Show m) {
        var mc = Minecraft.getInstance();
        if (mc.gui.screen() instanceof PanelScreen s) s.show(m);
        else if (m.open()) mc.gui.setScreen(new PanelScreen(m));
    }
    /** Launch test: what is on the screen. */
    public static String said() { return Minecraft.getInstance().gui.screen() instanceof PanelScreen s ? s.now.page() + ": " + s.now.rows().size() + " rows, " + s.now.notice().getString() : ""; }
    /** Launch test: clicks the button with this command, twice if it asks. */
    public static boolean press(String command) {
        if (!(Minecraft.getInstance().gui.screen() instanceof PanelScreen s)) return false;
        for (var r : s.now.rows()) if (r.command().matches(command)) { s.press(r); if ((r.flags() & PanelNet.CONFIRM) != 0) s.press(r); return true; }
        return false;
    }
    /** Launch test: writes in the open box, with or without saving. */
    public static boolean write(String text) { if (!(Minecraft.getInstance().gui.screen() instanceof PanelScreen s) || s.writing == null) return false; s.answer(text); return true; }
}
