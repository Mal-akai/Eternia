package eternia.fun;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** An item that says what it is for, one sentence to a line. */
final class Noted extends Item {
    private final String note;
    Noted(Properties p, String note) { super(p); this.note = note; }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        for (String s : note.split("(?<=\\.) ")) lines.accept(eternia.text.Emphasis.CHAT.of(s).withColor(0xffb8b0a0));
        super.appendHoverText(stack, context, display, lines, flag);
    }
}
