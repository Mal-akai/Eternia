package eternia.death;

import eternia.text.Emphasis;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Things that belong to a soul, so nobody can loot them from its body: every item in the tag eternia:soulbound, and any
 * single item that was bound by hand.
 */
public final class Soulbound {
    private Soulbound() {}
    static final TagKey<Item> ALWAYS = TagKey.create(Registries.ITEM, Death.id("soulbound"));
    private static final String MARK = "eternia_soulbound";

    static void register() {
        NeoForge.EVENT_BUS.addListener((ItemTooltipEvent e) -> { if (is(e.getItemStack())) e.getToolTip().add(1, Emphasis.CHAT.of("**Soulbound.** {+Nobody can loot it from your body.}")); });
    }
    public static boolean is(ItemStack s) { return s.is(ALWAYS) || s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBooleanOr(MARK, false); }
    /** Binds this one item, or frees it. What the tag names stays bound. */
    public static void bind(ItemStack s, boolean on) { CustomData.update(DataComponents.CUSTOM_DATA, s, t -> { if (on) t.putBoolean(MARK, true); else t.remove(MARK); }); }
}
