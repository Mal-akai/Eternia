package eternia.science;

import eternia.text.Emphasis;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * Coils in a row, switched on one after another, pull an iron slug along. Holding the trigger fills the capacitors at 10
 * kilowatts, and 30% of that ends up in the slug, about the best real coilguns do. Copper is not magnetic and stays put.
 */
final class Coilgun extends Item {
    static final double WATTS = 10_000, SHARE = .3, SLUG = .02, DAMAGE = 8, DRAG = .002;
    static final int MOST = 60, LEAST = 10;
    Coilgun(Properties p) { super(p); }

    /** Metres a second after charging for this many ticks: kinetic energy goes with the square of the speed. */
    static double speed(int ticks) { return Math.sqrt(2 * WATTS * ticks / 20 * SHARE / SLUG); }
    private static void say(Player p, String text) { p.sendOverlayMessage(Emphasis.CHAT.of(text)); }
    private static boolean ammo(Player p) { return p.isCreative() || p.getInventory().countItem(Science.IRON_SHOT.get()) > 0; }

    @Override public InteractionResult use(Level level, Player p, InteractionHand hand) {
        String no = !ammo(p) ? "{-You need Iron Shot.} Copper is not magnetic." : Packs.carried(p) < WATTS * LEAST / 20 ? "{-No power.} Carry a charged **Mana Battery**." : null;
        if (no != null) { if (level instanceof ServerLevel) say(p, no); return InteractionResult.FAIL; }
        p.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }
    /** Ticks of charge the batteries can pay for. */
    static int charged(Player p, int held) { return Math.min(Math.min(MOST, held), (int) (Packs.carried(p) / WATTS * 20)); }
    @Override public void onUseTick(Level level, LivingEntity e, ItemStack s, int left) {
        int held = getUseDuration(s, e) - left;
        if (!(level instanceof ServerLevel l) || !(e instanceof Player p) || held % 5 != 0) return;
        int n = charged(p, held);
        say(p, (n >= MOST ? "{+Full charge!}" : "Charging") + " **" + Math.round(speed(n)) + " m/s**");
        if (held <= MOST) l.playSound(null, p.blockPosition(), SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, .6f, .8f + held / 50f);
    }
    @Override public boolean releaseUsing(ItemStack s, Level level, LivingEntity e, int left) {
        if (!(level instanceof ServerLevel l) || !(e instanceof Player p)) return false;
        int n = charged(p, getUseDuration(s, e) - left);
        if (n < LEAST || !ammo(p) || !Packs.draw(l, p, WATTS * n / 20)) return false;
        if (!p.isCreative()) Works.take(p.getInventory(), Science.IRON_SHOT.get(), 1);
        fire(l, p, n);
        s.hurtAndBreak(1, p, p.getUsedItemHand() == InteractionHand.OFF_HAND ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND);
        p.getCooldowns().addCooldown(s, 6);
        return true;
    }
    static Shots.Shot fire(ServerLevel l, Player p, int ticks) {
        var way = p.getLookAngle();
        double v = speed(ticks);
        var shot = new Shots.Shot(p, p.getEyePosition(), way.scale(v / 20), DAMAGE * ticks / 20, DRAG, 0, Shots.soak(l, p.blockPosition(), 6));
        shot.through = 2;
        shot.spark = ParticleTypes.ELECTRIC_SPARK;
        if (!p.isCreative()) shot.drop = Science.IRON_SHOT.get();
        Shots.fire(l, shot);
        // Momentum of slug and gun are equal: up to 19 kilogram metres a second on 80 kilograms, drawn stronger so it can be felt.
        double back = SLUG * v / 80 / 20 * 5;
        p.push(way.x * -back, 0, way.z * -back);
        p.syncVelocity = true;
        l.playSound(null, p.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, .5f, 1.9f);
        Shots.bang(l, p.position(), p, 16);   // no powder, but anything faster than sound cracks
        return shot;
    }
    @Override public int getUseDuration(ItemStack s, LivingEntity e) { return 72000; }
    @Override public ItemUseAnimation getUseAnimation(ItemStack s) { return ItemUseAnimation.BOW; }
    @Override public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) {
        for (String line : List.of("**Hold right-click** to charge, **let go** to fire: **8 damage for each second**, up to **24**.", "Goes through **3 enemies**. Each one takes 30% of its energy.",
            "Uses **Iron Shot** and a **Mana Battery**: a full shot takes **30 kJ**.")) out.accept(Emphasis.CHAT.of(line));
    }
}
