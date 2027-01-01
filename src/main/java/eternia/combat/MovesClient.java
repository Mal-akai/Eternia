package eternia.combat;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;

/** Client only: the dodge key, holding the attack button for a heavy strike, and the words on the death screen after a fight. */
public final class MovesClient {
    private MovesClient() {}
    public static final KeyMapping DODGE = new KeyMapping(Moves.KEY, InputConstants.KEY_LALT, eternia.codex.Keys.CATEGORY);

    /** What beat the player who is looking at the death screen. */
    static List<Component> recap = List.of();

    private static boolean down, armed, winding, seen;
    private static int held, dodged = -100, need;
    private static net.minecraft.world.item.ItemStack with = net.minecraft.world.item.ItemStack.EMPTY;
    private static LocalPlayer who;

    static void install(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent e) -> e.register(DODGE));
        var game = NeoForge.EVENT_BUS;
        game.addListener((ClientTickEvent.Pre e) -> tick(Minecraft.getInstance()));
        // While a strike is wound up the same button must not start digging.
        game.addListener((InputEvent.InteractionKeyMappingTriggered e) -> {
            var mc = Minecraft.getInstance();
            if (!e.isAttack()) return;
            if (armed && held > 0) { e.setCanceled(true); e.setSwingHand(false); return; }
            if (mc.player != null && Clash.known(mc.player) && mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.MISS) ClientPacketDistributor.sendToServer(new Moves.Wind(Moves.MISS, 0));
        });
        game.addListener((ScreenEvent.Render.Post e) -> {
            var mc = Minecraft.getInstance(); var g = e.getGuiGraphics();
            if (e.getScreen() instanceof DeathScreen s) {
                int y = 6;
                for (var line : recap) for (var part : mc.font.split(line, s.width - 16)) { g.fill(s.width / 2 - mc.font.width(part) / 2 - 3, y - 1, s.width / 2 + mc.font.width(part) / 2 + 3, y + 9, 0x90100408); g.centeredText(mc.font, part, s.width / 2, y, 0xffffffff); y += 10; }
            } else if (e.getScreen() instanceof PauseScreen s && mc.player != null && Clash.known(mc.player))
                g.centeredText(mc.font, eternia.text.Emphasis.CHAT.of("{-You are in a fight!} **If you leave now, you lose it.**"), s.width / 2, 8, 0xffffffff);
        });
    }

    /** For the bar under the crosshair: how far the wind-up is, 0 to 1, or -1. */
    static float wound() { return winding ? Math.min(1, (held - Moves.HOLD) / (float) need) : -1; }

    private static void tick(Minecraft mc) {
        var p = mc.player;
        if (p == null) { down = armed = winding = false; who = null; return; }
        if (who != p) { who = p; down = armed = winding = false; dodged = -100; }
        boolean free = mc.gui.screen() == null;
        while (DODGE.consumeClick()) if (free) dodge(mc, p);

        boolean press = free && mc.options.keyAttack.isDown();
        if (press && !down) {
            // Outside a fight the button digs when it was pressed on a block.
            armed = able(mc, p) && (Clash.known(p) || mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.ENTITY); held = 0; with = p.getMainHandItem();
        } else if (press && armed) {
            held++;
            // The server lowers the weapon when somebody was quicker.
            boolean up = Swordplay.stance(p) == Swordplay.Stance.WIND, stopped = seen && !up; seen = winding && (seen || up);
            if (stopped) end(false);
            else if (!able(mc, p) || p.getMainHandItem() != with || winding && held > Moves.HOLD + need + Moves.READY) end(true);
            else if (held == Moves.HOLD) { winding = true; seen = false; need = Moves.need(p); ClientPacketDistributor.sendToServer(new Moves.Wind(Moves.WINDUP, 0)); }
        } else if (!press && down) {
            if (winding && held - Moves.HOLD >= need && able(mc, p)) strike(mc, p); else end(true);
        }
        down = press;
    }
    private static boolean able(Minecraft mc, LocalPlayer p) {
        return Moves.weapon(p) && !p.isUsingItem() && !mc.options.keyUse.isDown() && !p.isHandsBusy() && !p.isSpectator() && Swordplay.stance(p) != Swordplay.Stance.REEL && !Guard.broken(p);
    }
    private static void end(boolean tell) { if (winding && tell) ClientPacketDistributor.sendToServer(new Moves.Wind(Moves.LET_GO, 0)); winding = false; armed = false; }

    private static void strike(Minecraft mc, LocalPlayer p) {
        int at = mc.hitResult instanceof EntityHitResult hit ? hit.getEntity().getId() : -1;
        if (p.onGround()) { var look = p.getLookAngle().multiply(1, 0, 1); if (look.lengthSqr() > .01) p.setDeltaMovement(p.getDeltaMovement().add(look.normalize().scale(.3))); }
        ClientPacketDistributor.sendToServer(new Moves.Wind(Moves.STRIKE, at));
        p.swing(InteractionHand.MAIN_HAND, p.getMainHandItem().getAttackAnimation(), false);
        p.resetAttackStrengthTicker();
        end(false);
    }

    private static void dodge(Minecraft mc, LocalPlayer p) {
        if (!Moves.nimble(p) || !p.onGround() || p.tickCount - dodged < Moves.DASH_WAIT || Guard.bar(p) < Moves.LEAST + 5 || Swordplay.stance(p) == Swordplay.Stance.REEL) return;
        dodged = p.tickCount;
        var o = mc.options;
        double ahead = (o.keyUp.isDown() ? 1 : 0) - (o.keyDown.isDown() ? 1 : 0), aside = (o.keyLeft.isDown() ? 1 : 0) - (o.keyRight.isDown() ? 1 : 0), yaw = Math.toRadians(p.getYRot());
        if (ahead == 0 && aside == 0) ahead = -1;
        var to = new Vec3(-Math.sin(yaw) * ahead + Math.cos(yaw) * aside, 0, Math.cos(yaw) * ahead + Math.sin(yaw) * aside).normalize();
        if (p.isUsingItem()) mc.gameMode.releaseUsingItem(p);
        end(false);   // the server lets go by itself
        p.setDeltaMovement(to.x * Moves.SPEED, p.getDeltaMovement().y, to.z * Moves.SPEED);
        ClientPacketDistributor.sendToServer(new Moves.Dash((float) to.x, (float) to.z));
    }

    /** For the launch script. */
    public static void press() { dodge(Minecraft.getInstance(), Minecraft.getInstance().player); }
}
