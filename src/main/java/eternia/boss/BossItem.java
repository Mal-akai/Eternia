package eternia.boss;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** What bosses leave behind: a joke on the first line, plain instructions below, and maybe a right click. Made through {@link BossSpec}. */
public class BossItem extends Item {
    /** What a right click does. False when it could not be done: then it costs nothing. */
    @FunctionalInterface public interface Use { boolean with(ServerPlayer p, ServerLevel w, ItemStack stack); }
    /** What happens to somebody struck with it. {@code full} is false for a rushed swing. */
    @FunctionalInterface public interface Struck { void on(ServerPlayer p, ServerLevel w, LivingEntity foe, boolean full); }

    private final BossSpec from; private final String joke; private final List<String> lines; private final int wait; private final boolean spent; private final Use use;
    BossItem(Properties p, BossSpec from, String joke, List<String> lines, int wait, boolean spent, Use use) { super(p); this.from = from; this.joke = joke; this.lines = lines; this.wait = wait; this.spent = spent; this.use = use; }

    /** Something other things are made of, as smiths and hunters want it. */
    public static boolean material(ItemStack s) { return s.getItem() instanceof BossItem b && b.from != null; }

    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (use == null) return super.use(level, player, hand);
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
        if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        if (!use.with(p, p.level(), stack)) return InteractionResult.FAIL;
        if (wait > 0) p.getCooldowns().addCooldown(stack, wait);
        if (spent) stack.consume(1, p);
        return InteractionResult.SUCCESS;
    }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        tell(out, joke, lines);
        if (from != null) out.accept(Component.literal("From: ").append(Component.translatable("entity.eternia." + from.id)).withStyle(ChatFormatting.DARK_AQUA));
    }
    static void tell(Consumer<Component> out, String joke, List<String> lines) {
        if (!joke.isEmpty()) out.accept(Component.literal(joke).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        for (String l : lines) out.accept(Component.literal(l).withStyle(ChatFormatting.BLUE));
    }

    /** A weapon made from a boss, which may do something more when it strikes. */
    public static final class Weapon extends Item {
        private final String joke; private final List<String> lines; private final Struck struck;
        Weapon(Properties p, String joke, List<String> lines, Struck struck) { super(p); this.joke = joke; this.lines = lines; this.struck = struck; }
        @Override public void hurtEnemy(ItemStack stack, LivingEntity foe, LivingEntity by) {
            super.hurtEnemy(stack, foe, by);
            if (struck != null && by instanceof ServerPlayer p && foe != p) struck.on(p, p.level(), foe, p.getAttackStrengthScale(.5f) > .8f);
        }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) { tell(out, joke, lines); }
    }
}
