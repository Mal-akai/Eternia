package eternia.artisans;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.neoforge.registries.DeferredItem;
import eternia.text.Emphasis;

/** Magic ink, the enchanting table's fuel in place of lapis. Its quality decides what can be written and how strongly. */
final class Ink extends Item {
    /** By quality, Common first. The Common one keeps the id every ink had before there were qualities. */
    static final List<DeferredItem<Ink>> ALL=IntStream.range(0,Rules.NAME.length)
        .mapToObj(t->Artisans.ITEMS.registerItem(id(t),p->new Ink(p,t))).toList();
    static void register(){} // loading this class registers the items
    static String id(int tier){return tier==0?"magic_ink":Rules.NAME[tier].toLowerCase(Locale.ROOT)+"_magic_ink";}
    /** The quality of the ink in this stack, or -1 if it is not ink. */
    static int tier(ItemStack stack){return stack.getItem() instanceof Ink ink?ink.tier:-1;}
    /** "Rare ink", in the color of its quality. */
    static Component label(int tier){return Component.literal(Rules.NAME[tier]+" ink").withColor(Rules.COLOR[tier]);}

    final int tier;
    private Ink(Properties p,int tier){super(p);this.tier=tier;}
    @Override public Component getName(ItemStack stack){return super.getName(stack).copy().withColor(Rules.COLOR[tier]);}
    @Override public void appendHoverText(ItemStack stack,TooltipContext context,TooltipDisplay display,Consumer<Component> lines,TooltipFlag flag){
        for(String line:Enchanting.about(tier))lines.accept(Emphasis.CHAT.of(line).withStyle(s->s.getColor()==null?s.withColor(0xa8bcc8):s));
    }
}
