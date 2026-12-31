package eternia.unique;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * A sword called out of starlight for a while. It belongs to whoever called it and is gone when its time is up, when it
 * is dropped, and as soon as anyone else holds it. It never wears out, so two of them can't be crafted into a real one,
 * and it is not smith's work, so it can't be taken apart for metal.
 */
final class Conjured {
    private Conjured() {}
    private static final String KEY = "eterniaConjured";

    static ItemStack sword(ServerPlayer p, double damage, int seconds) {
        var s = new ItemStack(Items.DIAMOND_SWORD);
        var tag = new CompoundTag();
        tag.putString("by", p.getUUID().toString()); tag.putLong("until", System.currentTimeMillis() + seconds * 1000L);
        var root = new CompoundTag(); root.put(KEY, tag);
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        s.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        s.set(DataComponents.ITEM_NAME, Component.literal("Borrowed Star").withColor(0x9ff4ff));
        s.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("Gone in " + seconds + " seconds, or when you let go.").withStyle(x -> x.withItalic(false).withColor(0x9fd8ff)))));
        s.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        s.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder()
            .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, damage - 1, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
            .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -2.2, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND).build());
        s.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("eternia", "forged_sword"));
        s.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), List.of(), List.of(0x50edec, 0xffffff, 0x3a4b8c)));
        return s;
    }
    static boolean is(ItemStack s) { var c = s.get(DataComponents.CUSTOM_DATA); return c != null && c.contains(KEY); }
    /** Whether this may still be in this player's hands. */
    static boolean keeps(ServerPlayer p, ItemStack s) {
        var t = s.get(DataComponents.CUSTOM_DATA).copyTag().getCompoundOrEmpty(KEY);
        return p.isAlive() && t.getStringOr("by", "").equals(p.getUUID().toString()) && t.getLongOr("until", 0) > System.currentTimeMillis();
    }
    static int sweep(ServerPlayer p, boolean all) {
        int gone = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) { var s = p.getInventory().getItem(i); if (is(s) && (all || !keeps(p, s))) { p.getInventory().setItem(i, ItemStack.EMPTY); gone++; } }
        var held = p.containerMenu.getCarried();
        if (is(held) && (all || !keeps(p, held))) { p.containerMenu.setCarried(ItemStack.EMPTY); gone++; }
        return gone;
    }
    static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 10 == 0 && sweep(p, false) > 0) Uniques.say(p, "Your borrowed star has gone home");
        });
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> { if (!e.getLevel().isClientSide() && e.getEntity() instanceof ItemEntity i && is(i.getItem())) e.setCanceled(true); });
    }
}
