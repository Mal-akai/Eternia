package eternia.story;

import eternia.text.Emphasis;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** The loaf from Barrow's rye. One bite a day, and there is always some left. */
final class BarrowLoaf extends Item {
    BarrowLoaf(Properties p) { super(p); }
    /** Days count from 1, so that a loaf nobody has bitten yet is always ready. */
    private static long today(Level l) { return l.getGameTime() / 24000 + 1; }
    private static long bitten(ItemStack s) { return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getLongOr("bitten", 0); }
    @Override public InteractionResult use(Level l, Player p, InteractionHand hand) {
        if (bitten(p.getItemInHand(hand)) < today(l)) return super.use(l, p, hand);
        if (p instanceof ServerPlayer s) s.sendOverlayMessage(Emphasis.CHAT.of("One bite a day. {-Leave some for April.}"));
        return InteractionResult.FAIL;
    }
    @Override public ItemStack finishUsingItem(ItemStack stack, Level l, LivingEntity who) {
        var rest = stack.copy();
        super.finishUsingItem(stack, l, who);
        CustomData.update(DataComponents.CUSTOM_DATA, rest, t -> t.putLong("bitten", today(l)));
        return rest;
    }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        for (String s : new String[] {"Ugly. Hard. {+Never used up.}", "**One bite a day:** it fills you right up."}) lines.accept(Emphasis.CHAT.of(s).withColor(0xffb8b0a0));
        super.appendHoverText(stack, context, display, lines, flag);
    }
}
