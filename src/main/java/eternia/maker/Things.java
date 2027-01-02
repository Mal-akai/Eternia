package eternia.maker;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;

/** Special items: any item with a name, a story and powers of its own, kept under a number and made anew each time one is given. */
public final class Things {
    private Things() {}
    /** On every copy: which special item it is, so that a quest knows it again. */
    private static final String MARK = "eternia_thing";

    /** What a special item can do for whoever holds or wears it: one click adds a {@code step}, and after {@code most} it is gone again. */
    public enum Power {
        HEALTH("More health", Attributes.MAX_HEALTH, 10, 100, true), DAMAGE("Hits harder", Attributes.ATTACK_DAMAGE, 10, 100, true), SPEED("Runs faster", Attributes.MOVEMENT_SPEED, 10, 50, true),
        JUMP("Jumps higher", Attributes.JUMP_STRENGTH, 20, 100, true), DIG("Digs faster", Attributes.BLOCK_BREAK_SPEED, 20, 200, true), ARMOR("Armour", Attributes.ARMOR, 2, 10, false), LUCK("Luck", Attributes.LUCK, 1, 5, false);
        public final String title; final Holder<Attribute> what; public final int step, most; final boolean percent;
        Power(String title, Holder<Attribute> what, int step, int most, boolean percent) { this.title = title; this.what = what; this.step = step; this.most = most; this.percent = percent; }
        public String id() { return name().toLowerCase(Locale.ROOT); }
        public String said(int n) { return n == 0 ? "" : "+" + n + (percent ? "%" : ""); }
    }
    public static Power power(String id) { for (var x : Power.values()) if (x.id().equals(id)) return x; return null; }

    /** One of these as it is given to a player, or nothing if there is no such item any more. */
    public static ItemStack make(MinecraftServer s, String id, int count) {
        var t = Made.of(s).thing(id); if (t == null) return ItemStack.EMPTY;
        var out = Made.read(s, t, "item"); if (out.isEmpty()) return out;
        out.setCount(Math.clamp(count, 1, out.getMaxStackSize()));
        return dress(out, t, id);
    }
    /** Gives an item the name, story, colour and powers that are written down for it. */
    public static ItemStack dress(ItemStack out, CompoundTag t, String id) {
        var rarity = Rarity.values()[Math.clamp(t.getIntOr("color", 2), 0, Rarity.values().length - 1)];
        out.set(DataComponents.RARITY, rarity);
        out.set(DataComponents.CUSTOM_NAME, Component.literal(t.getStringOr("name", "?")).withStyle(x -> x.withItalic(false).withColor(rarity.color())));
        var lore = new ArrayList<Component>(out.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines());
        for (String line : lines(t.getStringOr("lore", ""))) lore.add(Component.literal(line).withStyle(x -> x.withItalic(true).withColor(0xb9a8d8)));
        if (!lore.isEmpty()) out.set(DataComponents.LORE, new ItemLore(lore));
        if (t.getBooleanOr("shine", true)) out.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        if (t.getBooleanOr("tough", false)) out.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        var wear = out.get(DataComponents.EQUIPPABLE); var slot = wear == null ? EquipmentSlotGroup.HAND : EquipmentSlotGroup.bySlot(wear.slot());
        var stats = out.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY); var powers = t.getCompoundOrEmpty("powers");
        for (var x : Power.values()) { int n = powers.getIntOr(x.id(), 0); if (n > 0) stats = stats.withModifierAdded(x.what, new AttributeModifier(Identifier.fromNamespaceAndPath("eternia", "made_" + id + "_" + x.id()), x.percent ? n / 100.0 : n, x.percent ? AttributeModifier.Operation.ADD_MULTIPLIED_BASE : AttributeModifier.Operation.ADD_VALUE), slot); }
        if (!powers.isEmpty()) out.set(DataComponents.ATTRIBUTE_MODIFIERS, stats);
        CustomData.update(DataComponents.CUSTOM_DATA, out, d -> d.putString(MARK, id));
        return out;
    }
    /** Which special item this is, or "". */
    public static String id(ItemStack s) { var d = s.get(DataComponents.CUSTOM_DATA); return d == null ? "" : d.copyTag().getStringOr(MARK, ""); }
    /** A story broken into lines of a tooltip. */
    private static List<String> lines(String text) {
        var out = new ArrayList<String>(); var line = new StringBuilder();
        for (String w : text.split(" ")) { if (line.length() > 0 && line.length() + w.length() > 38) { out.add(line.toString()); line.setLength(0); } if (line.length() > 0) line.append(' '); line.append(w); }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }
    /** A new one, from what somebody holds. */
    public static String keep(MinecraftServer s, ItemStack from) {
        var t = new CompoundTag(); t.put("item", Made.write(s, from.copyWithCount(1))); t.putString("name", Made.tidy(from.getHoverName().getString(), 40)); return Made.of(s).add(Made.THINGS, t);
    }
}
