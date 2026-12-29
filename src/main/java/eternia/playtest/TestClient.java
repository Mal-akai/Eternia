package eternia.playtest;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client only: the U key (it does nothing for someone who is not an operator) and what the server sends. */
public final class TestClient {
    private TestClient() {}
    static final KeyMapping OPEN = new KeyMapping(TestClientKeys.OPEN, InputConstants.KEY_U, eternia.codex.Keys.CATEGORY);

    static void install(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent e) -> e.register(OPEN));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            var mc = Minecraft.getInstance();
            while (OPEN.consumeClick()) if (mc.player != null && mc.gui.screen() == null
                && mc.player.connection.getCommands().getRoot().getChild("playtest") != null) mc.player.connection.sendCommand("playtest");
        });
    }

    static void receive(TestMessages.Show m) {
        var mc = Minecraft.getInstance();
        if (!m.pages().isEmpty()) mc.gui.setScreen(new TestScreen(m.pages()));
        else if (mc.gui.screen() instanceof TestScreen s) s.notice = m.notice();
    }

    /** Launch test: what the last button said. */
    public static String said() { return Minecraft.getInstance().gui.screen() instanceof TestScreen s ? s.notice.getString() : ""; }
    /** Launch test: opens a page, optionally with a search, and says how many buttons it shows. */
    public static int show(int page, String search) { return Minecraft.getInstance().gui.screen() instanceof TestScreen s ? s.show(page, search) : -1; }
}
