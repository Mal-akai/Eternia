package eternia.story;

import eternia.text.Voice;
import eternia.text.Emphasis;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** A rose from Veyr, frozen outside and burning inside. In a hand it keeps the cold away ({@code Exposure}), and it knows where home is. */
final class EmberRose extends Item {
    EmberRose(Properties p) { super(p); }
    @Override public InteractionResult use(Level l, Player p, InteractionHand hand) {
        if (p instanceof ServerPlayer s) { Voice.STORY.say("The rose leans to its roots", Story.veyr(s)).icon(s.getItemInHand(hand)).from("Ember Rose").to(s); s.getCooldowns().addCooldown(p.getItemInHand(hand), 20); }
        return InteractionResult.SUCCESS;
    }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        for (String s : new String[] {"Frozen outside. {+Burning inside.}", "**Hold it:** the cold can't hurt you.", "**Right-click:** shows the way to Veyr."}) lines.accept(Emphasis.CHAT.of(s).withColor(0xffb8b0a0));
        super.appendHoverText(stack, context, display, lines, flag);
    }
}
