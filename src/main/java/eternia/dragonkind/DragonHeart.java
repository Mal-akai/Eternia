package eternia.dragonkind;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** A dragon's heart remembers how old the dragon was. Eating one is worth more the older it was: eternia.race.DragonBlood. */
public final class DragonHeart {
    private DragonHeart() {}
    private static final String AGE = "eternia_dragon_age";
    /** Dragons younger than this leave no heart, so hearts from before ages were kept count as this. */
    static final int YOUNGEST = 2;
    /** PROVISIONAL BALANCE: what a heart is worth, from the youngest that has one to the oldest. */
    private static final int[] WORTH = {1, 3, 8};

    /** Whose heart this is, or null for anything else. */
    public static TaoAffinity of(ItemStack s) {
        var id = BuiltInRegistries.ITEM.getKey(s.getItem());
        return id.getNamespace().equals(Dragonkind.ID) && id.getPath().endsWith("_heart") ? TaoAffinity.find(id.getPath().substring(0, id.getPath().length() - 6)) : null;
    }
    public static void stamp(ItemStack s, int age) {
        if (of(s) == null) return;
        var tag = new CompoundTag();
        tag.putInt(AGE, age);
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }
    private static int age(ItemStack s) { return Math.clamp(s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getIntOr(AGE, YOUNGEST), YOUNGEST, YOUNGEST + WORTH.length - 1); }
    public static int worth(ItemStack s) { return WORTH[age(s) - YOUNGEST]; }

    static void describe(ItemStack s, List<Component> lines) {
        if (of(s) == null || lines.isEmpty()) return;
        lines.add(1, Component.literal(TaoRank.forBand(age(s)).label + (worth(s) == 1 ? "" : " • worth " + worth(s) + " hearts")).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
    }
}
