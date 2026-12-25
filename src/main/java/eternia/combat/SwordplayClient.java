package eternia.combat;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Client only: the stab key, and its drag on the player this client moves. */
public final class SwordplayClient {
    private SwordplayClient() {}

    public static final KeyMapping STAB = new KeyMapping("key.eternia.sword_stab", InputConstants.KEY_C, eternia.codex.Keys.CATEGORY);
    /** What the server was last told, and for which player (respawning makes a new one). */
    private static boolean told;
    private static LocalPlayer toldFor;

    static void install(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent e) -> e.register(STAB));
        NeoForge.EVENT_BUS.addListener(SwordplayClient::tick);
    }

    private static void tick(PlayerTickEvent.Pre e) {
        if (!(e.getEntity() instanceof LocalPlayer p) || p != Minecraft.getInstance().player) return;
        if (toldFor != p) { toldFor = p; told = false; }
        boolean held = STAB.isDown() && Minecraft.getInstance().gui.screen() == null;
        if (held != told) { told = held; ClientPacketDistributor.sendToServer(new Swordplay.Stab(held)); }
        if (!held) return;
        var v = p.getDeltaMovement();
        var s = Swordplay.find(p, v.y);
        if (s != Swordplay.Stance.NONE) p.setDeltaMovement(Swordplay.drag(s, p.onGround(), v));
    }

    /** The stance of the player with this entity id, for the model and hand renderers. */
    public static Swordplay.Stance stance(int entity) {
        var level = Minecraft.getInstance().level;
        return level != null && level.getEntity(entity) instanceof Player p ? Swordplay.stance(p) : Swordplay.Stance.NONE;
    }
}
