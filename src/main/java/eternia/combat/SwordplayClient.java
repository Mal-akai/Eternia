package eternia.combat;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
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
        NeoForge.EVENT_BUS.addListener(SwordplayClient::bar);
        if (!ModList.get().isLoaded("entity_model_features")) return;
        try { eternia.vfx.FreshPose.install(); }
        catch (Exception | LinkageError e) { LogUtils.getLogger().warn("Eternia: this version of Entity Model Features has no pose hook we know; sword poses may look off with Fresh Animations", e); }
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

    private static final int BAR = 42;

    /** The guard bar below the crosshair: only while guarding or while the guard is not whole; red and blinking when broken. */
    private static void bar(RenderGuiLayerEvent.Post e) {
        var mc = Minecraft.getInstance();
        if (!e.getName().equals(VanillaGuiLayers.CROSSHAIR) || mc.player == null || mc.player.isSpectator()) return;
        int now = Guard.bar(mc.player);
        if (now >= Guard.FULL && !guarding(mc.player)) return;
        var g = e.getGuiGraphics();
        int x = (g.guiWidth() - BAR) / 2, y = g.guiHeight() / 2 + 14;
        g.fill(x - 1, y - 1, x + BAR + 1, y + 4, 0xc0101014);
        if (now < 0) { g.fill(x, y, x + BAR, y + 3, mc.player.tickCount / 4 % 2 == 0 ? 0xffd04030 : 0xff702018); return; }
        g.fill(x, y, x + BAR * now / Guard.FULL, y + 3, now <= 35 ? 0xffe07040 : 0xffeac27c);
    }

    /** Whether this player is holding up the sword in their main hand (for the model). */
    public static boolean guarding(Player p) {
        return p.isUsingItem() && p.getUsedItemHand() == InteractionHand.MAIN_HAND
            && p.getUseItem().is(ItemTags.SWORDS) && p.getUseItem().has(DataComponents.BLOCKS_ATTACKS);
    }
}
