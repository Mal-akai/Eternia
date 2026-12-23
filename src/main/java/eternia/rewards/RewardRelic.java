package eternia.rewards;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A reward relic: one of 50 one-of-a-kind items that cannot be crafted or found. They come only from creative mode
 * or an operator's /give, for event prizes, trades and special rewards. They do nothing by themselves; a later
 * system or a server event can give any of them a purpose.
 */
public final class RewardRelic extends Item {
    public RewardRelic(Properties p) { super(p); }

    @Override public boolean isFoil(ItemStack stack) { return true; }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.literal("Reward Relic • One of a kind").withStyle(ChatFormatting.GOLD));
        lines.accept(Component.literal("Cannot be crafted or found. Awarded, never made.").withStyle(ChatFormatting.DARK_GRAY));
        super.appendHoverText(stack, context, display, lines, flag);
    }
}
