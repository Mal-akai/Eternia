package eternia.story;

import eternia.city.Capital;
import eternia.death.Zones;
import eternia.text.Emphasis;
import eternia.text.Voice;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * The lantern every new player makes. Held up for a few seconds it brings its owner back to Veyr, once a Minecraft day.
 * In a hand it keeps the cold away ({@code Exposure}). It is soulbound (item tag), so nobody loses it by dying.
 */
public final class Homelight extends Item {
    /** How long it is held up, and how long the flame rests afterwards (ticks). */
    public static final int HOLD = 100, REST = 24000;
    Homelight(Properties p) { super(p); }

    /** Why it can't bring this player home now, or null. */
    public static String refusal(ServerPlayer p) {
        var l = p.level(); var world = l.getServer().overworld();
        if (!l.dimension().identifier().getNamespace().equals("minecraft")) return "Veyr is **too far away** from this place.";
        if (Zones.of(p) == Zones.Zone.DEAD) return "{-Not in a dead zone.} Walk out of it first.";
        if (!Capital.ready(world)) return "{-There is no Veyr in this world yet.}";
        if (p.hurtTime > 0) return "{-Something bites you!} Get away first.";
        long left = Story.rests(p);
        return left > 0 ? "The flame is **resting**. Ready in **" + Math.max(1, (left + 1199) / 1200) + " min**." : null;
    }

    @Override public InteractionResult use(Level l, Player p, InteractionHand hand) {
        if (p instanceof ServerPlayer s && refusal(s) instanceof String no) { s.sendOverlayMessage(Emphasis.CHAT.of(no)); return InteractionResult.FAIL; }
        if (p instanceof ServerPlayer s) s.sendOverlayMessage(Emphasis.CHAT.of("**Keep holding it.** {+It is taking you home...}"));
        p.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }
    @Override public int getUseDuration(ItemStack stack, LivingEntity who) { return HOLD; }
    @Override public ItemUseAnimation getUseAnimation(ItemStack stack) { return ItemUseAnimation.BOW; }
    @Override public void onUseTick(Level l, LivingEntity who, ItemStack stack, int left) {
        if (!(who instanceof ServerPlayer p) || !(l instanceof ServerLevel w)) return;
        if (p.hurtTime > 0) { p.stopUsingItem(); p.sendOverlayMessage(Emphasis.CHAT.of(refusal(p))); return; }
        int t = HOLD - left;
        if (t % 4 == 0) { double a = t * .35, r = 1.6 - t * .012; w.sendParticles(ParticleTypes.FLAME, p.getX() + Math.cos(a) * r, p.getY() + t * .02, p.getZ() + Math.sin(a) * r, 2, .05, .1, .05, .005); w.sendParticles(ParticleTypes.CHERRY_LEAVES, p.getX() - Math.cos(a) * r, p.getY() + 2, p.getZ() - Math.sin(a) * r, 1, .1, .1, .1, 0); }
        if (t % 20 == 0) w.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, .6f, .8f + t * .008f);
    }
    @Override public ItemStack finishUsingItem(ItemStack stack, Level l, LivingEntity who) {
        if (!(who instanceof ServerPlayer p) || !(l instanceof ServerLevel w)) return stack;
        if (refusal(p) instanceof String no) { p.sendOverlayMessage(Emphasis.CHAT.of(no)); return stack; }
        w.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 1, p.getZ(), 40, .4, .8, .4, .05);
        p.stopRiding(); p.resetFallDistance(); Story.rest(p, REST);
        Capital.home(p);
        p.level().sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 1, p.getZ(), 40, .4, .8, .4, .05);
        p.level().playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, .8f, 1.2f);
        Voice.STORY.say("Home again", "{+Nothing can hurt you here.} The flame rests for a day, about **20 minutes**.").icon(stack).from("Homelight").to(p);
        return stack;
    }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        for (String s : new String[] {"It knows the way back.", "**Hold right-click:** {+brings you home to Veyr.}", "Once a day. {-Not in a dead zone.}", "**In your hand:** the cold can't hurt you."}) lines.accept(Emphasis.CHAT.of(s).withColor(0xffb8b0a0));
        super.appendHoverText(stack, context, display, lines, flag);
    }
}
