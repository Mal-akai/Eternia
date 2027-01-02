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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.entity.PartEntity;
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

    private static boolean down, armed, winding, seen, waiting;
    private static Entity aimed;
    private static int held, dodged = -100, need;
    /** The slot and the item in it: the stack itself is a new one each time the server tells of its wear. */
    private static int slot; private static net.minecraft.world.item.Item with;
    private static LocalPlayer who;

    static void install(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent e) -> e.register(DODGE));
        var game = NeoForge.EVENT_BUS;
        game.addListener((ClientTickEvent.Pre e) -> tick(Minecraft.getInstance()));
        // While a strike is wound up the same button must not start digging.
        game.addListener((InputEvent.InteractionKeyMappingTriggered e) -> {
            var mc = Minecraft.getInstance();
            if (!e.isAttack()) return;
            var p = mc.player;
            if (p == null || mc.hitResult == null) return;
            var at = mc.hitResult instanceof EntityHitResult hit ? hit.getEntity() : null;
            if (armed && (at == null || waiting || winding)) { e.setCanceled(true); e.setSwingHand(false); return; }
            // The button waits to see whether it is let go (a quick blow) or held (a heavy strike): a quick blow before
            // every heavy one would only wake the guard it is meant to break. Whoever the foe is.
            boolean air = mc.hitResult.getType() == HitResult.Type.MISS;
            if (able(mc, p) && (alive(at) || air && Clash.known(p) || at == null && foeAhead(mc, p) && (air || !digs(mc, p)))) {
                waiting = true; aimed = at; e.setCanceled(true); e.setSwingHand(false);
            }
        });
        game.addListener((ScreenEvent.Render.Post e) -> {
            var mc = Minecraft.getInstance(); var g = e.getGuiGraphics();
            if (e.getScreen() instanceof DeathScreen s) {
                if (recap.isEmpty()) return;
                var all = recap.stream().flatMap(line -> mc.font.split(line, Math.min(400, s.width - 20)).stream()).toList();
                int wide = all.stream().mapToInt(mc.font::width).max().orElse(0) / 2 + 7, mid = s.width / 2, high = all.size() * 10;
                g.fill(mid - wide - 1, 0, mid + wide + 1, high + 9, 0xff8a2a2a); g.fill(mid - wide, 0, mid + wide, high + 8, 0xf0140a10);
                int y = 4;
                for (var part : all) { g.centeredText(mc.font, part, mid, y, 0xffffffff); y += 10; }
            } else if (e.getScreen() instanceof PauseScreen s && mc.player != null && Clash.known(mc.player) && !Clash.practising(mc.player))
                g.centeredText(mc.font, eternia.text.Emphasis.CHAT.of("{-You are in a fight!} **If you leave now, you lose it.**"), s.width / 2, 8, 0xffffffff);
        });
    }

    /** For the bar under the crosshair: how far the wind-up is, 0 to 1, or -1. */
    static float wound() { return winding ? Math.min(1, (held - Moves.HOLD) / (float) need) : -1; }

    private static boolean alive(Entity at) { return at instanceof LivingEntity && !(at instanceof ArmorStand) || at instanceof PartEntity<?>; }
    /** Whether the thing in hand is the tool for the block in the way. */
    private static boolean digs(Minecraft mc, LocalPlayer p) {
        return mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit && p.getMainHandItem().getDestroySpeed(mc.level.getBlockState(hit.getBlockPos())) > 1.5f;
    }
    /** Whether a foe stands right ahead, so that a press on the ground between is meant for them and not for digging. */
    private static boolean foeAhead(Minecraft mc, LocalPlayer p) {
        var look = p.getLookAngle().multiply(1, 0, 1).normalize();
        for (var o : mc.level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(6), x -> x instanceof Player ? Clash.known(p) : x instanceof Enemy || x instanceof Mob m && m.isAggressive()))
            if (o != p && o.isAlive() && !o.isInvisible() && o.distanceToSqr(p) < 36 && o.position().subtract(p.position()).multiply(1, 0, 1).normalize().dot(look) > .85) return true;
        return false;
    }
    /** The press was short: the quick blow lands where the cross hair is now, or on whoever it was on when the button went down. */
    private static void quick(Minecraft mc, LocalPlayer p) {
        waiting = false;
        if (p.isUsingItem() || p.isHandsBusy() || !p.isAlive() || mc.gameMode == null) return;
        var at = mc.hitResult instanceof EntityHitResult hit ? hit.getEntity() : aimed != null && aimed.isAlive() && p.isWithinAttackRange(p.getMainHandItem(), aimed.getBoundingBox(), .3) && p.hasLineOfSight(aimed) ? aimed : null;
        aimed = null;
        if (at != null) mc.gameMode.attack(p, at); else p.resetAttackStrengthTicker();
        p.swing(InteractionHand.MAIN_HAND, p.getMainHandItem().getAttackAnimation(), false);
    }

    private static void tick(Minecraft mc) {
        var p = mc.player;
        if (p == null) { down = armed = winding = waiting = false; aimed = null; who = null; return; }
        if (who != p) { who = p; down = armed = winding = waiting = false; aimed = null; dodged = -100; }
        boolean free = mc.gui.screen() == null;
        while (DODGE.consumeClick()) if (free) dodge(mc, p);

        boolean press = free && mc.options.keyAttack.isDown();
        if (press && !down) {
            // Outside a fight the button digs when it was pressed on a block.
            armed = able(mc, p) && (waiting || mc.hitResult instanceof EntityHitResult hit && alive(hit.getEntity())); held = 0; with = p.getMainHandItem().getItem(); slot = p.getInventory().getSelectedSlot();
        } else if (press && !armed && waiting) {
            armed = true; held = 1; with = p.getMainHandItem().getItem(); slot = p.getInventory().getSelectedSlot();   // the click itself arrives after this tick's look at the button
        } else if (press && armed) {
            held++;
            // The server lowers the weapon when somebody was quicker.
            boolean up = Swordplay.stance(p) == Swordplay.Stance.WIND, stopped = winding && seen && !up; seen = winding && (seen || up);
            if (stopped) end(false);
            else if (!able(mc, p) && waiting) { quick(mc, p); armed = false; }
            else if (!able(mc, p) || !p.getMainHandItem().is(with) || p.getInventory().getSelectedSlot() != slot || winding && held > Moves.HOLD + need + Moves.READY) end(true);
            else if (held == Moves.HOLD && !can(p, Moves.COST)) { if (waiting) quick(mc, p); armed = false; weak(mc); }
            else if (held == Moves.HOLD) { winding = true; seen = waiting = false; aimed = null; need = Moves.need(p); ClientPacketDistributor.sendToServer(new Moves.Wind(Moves.WINDUP, 0)); }
        } else if (!press && down) {
            if (winding && held - Moves.HOLD >= need && able(mc, p)) strike(mc, p); else end(true);
        }
        if (waiting && !press) quick(mc, p);
        down = press;
    }
    private static boolean able(Minecraft mc, LocalPlayer p) {
        return Moves.weapon(p) && !p.isUsingItem() && !mc.options.keyUse.isDown() && !p.isHandsBusy() && !p.isSpectator() && Swordplay.stance(p) != Swordplay.Stance.REEL && !Guard.broken(p);
    }
    private static void end(boolean tell) { if (winding && tell) ClientPacketDistributor.sendToServer(new Moves.Wind(Moves.LET_GO, 0)); winding = armed = seen = false; }

    private static void strike(Minecraft mc, LocalPlayer p) {
        int at = mc.hitResult instanceof EntityHitResult hit ? hit.getEntity().getId() : -1;
        if (p.onGround()) { var look = p.getLookAngle().multiply(1, 0, 1); if (look.lengthSqr() > .01) p.setDeltaMovement(p.getDeltaMovement().add(look.normalize().scale(.3))); }
        ClientPacketDistributor.sendToServer(new Moves.Wind(Moves.STRIKE, at));
        p.swing(InteractionHand.MAIN_HAND, p.getMainHandItem().getAttackAnimation(), false);
        p.resetAttackStrengthTicker();
        end(false);
    }

    /** Whether there is Stamina for a move, as far as this game knows. */
    private static boolean can(LocalPlayer p, float percent) { int most = eternia.artisans.CharacterPanel.staminaMax(); return p.isCreative() || most <= 0 || eternia.artisans.CharacterPanel.stamina() * 100f >= most * percent; }
    private static void weak(Minecraft mc) { mc.player.sendOverlayMessage(eternia.text.Emphasis.CHAT.of("{-Not enough Stamina.} Wait a moment")); }

    private static void dodge(Minecraft mc, LocalPlayer p) {
        if (!Moves.nimble(p) || !p.onGround() && !p.isInWater() || p.tickCount - dodged < Moves.DASH_WAIT || Swordplay.stance(p) == Swordplay.Stance.REEL) return;
        if (!can(p, Moves.DASH)) { weak(mc); return; }
        dodged = p.tickCount;
        var o = mc.options;
        double ahead = (o.keyUp.isDown() ? 1 : 0) - (o.keyDown.isDown() ? 1 : 0), aside = (o.keyLeft.isDown() ? 1 : 0) - (o.keyRight.isDown() ? 1 : 0), yaw = Math.toRadians(p.getYRot());
        // In water there is an up and a down too.
        boolean wet = p.isInWater(); double lift = !wet ? 0 : (o.keyJump.isDown() ? 1 : 0) - (o.keyShift.isDown() ? 1 : 0);
        if (ahead == 0 && aside == 0 && lift == 0) ahead = -1;
        var to = new Vec3(-Math.sin(yaw) * ahead + Math.cos(yaw) * aside, lift, Math.cos(yaw) * ahead + Math.sin(yaw) * aside).normalize();
        if (p.isUsingItem()) mc.gameMode.releaseUsingItem(p);
        end(false);   // the server lets go by itself
        double speed = wet ? Moves.WET : Moves.SPEED;
        p.setDeltaMovement(to.x * speed, lift == 0 ? p.getDeltaMovement().y : to.y * speed, to.z * speed);
        ClientPacketDistributor.sendToServer(new Moves.Dash((float) to.x, (float) to.z));
    }

    /** For the launch script. */
    public static void press() { dodge(Minecraft.getInstance(), Minecraft.getInstance().player); }
}
