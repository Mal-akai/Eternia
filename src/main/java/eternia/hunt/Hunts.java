package eternia.hunt;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Hunting: monster parts and motes, the adventurer gear made from them, and the bounty board.
 * Gear fills the steps between vanilla and Eternia's metals: Hunter's armour and the Magisteel Sword sit just above
 * iron, Slateback armour and the Orichalcum Sword just above diamond and below the Adamantite Blade.
 * PROVISIONAL BALANCE: every number here is a first playtest value. PROVISIONAL NAMES: Hunter's, Slateback, the
 * draught and the tonic are Claude's, for Aristotle to confirm.
 */
public final class Hunts {
    private Hunts() {}

    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("eternia");
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("eternia");
    static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "eternia");
    /** For the client launch test: where the first notice's button is, and whether that goal is accepted. */
    public static final int[] TEST_BUTTON = new int[3];
    private static final ArmorType[] SLOTS = {ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS};

    static final Map<String, DeferredItem<Item>> GEAR = new LinkedHashMap<>();
    public static final DeferredBlock<BountyBoard> BOARD = BLOCKS.registerBlock("bounty_board", BountyBoard::new,
        () -> BlockBehaviour.Properties.of().strength(2f, 3f).sound(SoundType.WOOD).noOcclusion().ignitedByLava());
    static final DeferredItem<BlockItem> BOARD_ITEM = ITEMS.registerSimpleBlockItem(BOARD);

    static {
        Parts.register(); Fieldcraft.register();
        armour("hunter", new ArmorMaterial(22, Map.of(ArmorType.BOOTS, 2, ArmorType.LEGGINGS, 5, ArmorType.CHESTPLATE, 6, ArmorType.HELMET, 3, ArmorType.BODY, 6),
            15, SoundEvents.ARMOR_EQUIP_LEATHER, 1f, 0f, repairs("hunter"), asset("hunter")), .02, Rarity.UNCOMMON);
        armour("slateback", new ArmorMaterial(35, Map.of(ArmorType.BOOTS, 3, ArmorType.LEGGINGS, 6, ArmorType.CHESTPLATE, 8, ArmorType.HELMET, 3, ArmorType.BODY, 11),
            12, SoundEvents.ARMOR_EQUIP_IRON, 2.5f, .05f, repairs("slateback"), asset("slateback")), 0, Rarity.RARE);
        gear("magisteel_sword", () -> new Item.Properties().sword(new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL, 750, 7f, 2.5f, 16, repairs("magisteel")), 0f, -2.15f).attributes(eternia.forging.Forging.legacyStats(13.5,1.85)).rarity(Rarity.UNCOMMON));
        gear("orichalcum_sword", () -> new Item.Properties().sword(new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1800, 8.5f, 3.5f, 18, repairs("orichalcum")), 0f, -2.4f).attributes(eternia.forging.Forging.legacyStats(18.5,1.6)).rarity(Rarity.RARE));
        drink("resin_draught", "Regeneration for 45 seconds", () -> new MobEffectInstance(MobEffects.REGENERATION, 900, 0));
        drink("stoneward_tonic", "Resistance for 60 seconds", () -> new MobEffectInstance(MobEffects.RESISTANCE, 1200, 0));
    }

    private static void gear(String id, java.util.function.Supplier<Item.Properties> props) { GEAR.put(id, ITEMS.registerItem(id, Item::new, props)); }

    private static void armour(String set, ArmorMaterial material, double speed, Rarity rarity) {
        for (ArmorType slot : SLOTS)
            gear(set + "_" + slot.getName(), () -> {
                var p = new Item.Properties().humanoidArmor(material, slot).rarity(rarity);
                return speed == 0 ? p : p.attributes(material.createAttributes(slot).withModifierAdded(Attributes.MOVEMENT_SPEED,
                    new AttributeModifier(id(set + "_" + slot.getName() + "_speed"), speed, AttributeModifier.Operation.ADD_MULTIPLIED_BASE), EquipmentSlotGroup.bySlot(slot.getSlot())));
            });
    }

    private static void drink(String id, String what, java.util.function.Supplier<MobEffectInstance> effect) {
        GEAR.put(id, ITEMS.registerItem(id, p -> new Drink(p, what), () -> new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON).usingConvertsTo(Items.GLASS_BOTTLE)
            .component(DataComponents.CONSUMABLE, Consumables.defaultDrink().onConsume(new ApplyStatusEffectsConsumeEffect(effect.get())).build())));
    }

    private static final class Drink extends Item {
        final String what;
        Drink(Properties p, String what) { super(p); this.what = what; }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
            lines.accept(Component.literal(what).withStyle(ChatFormatting.BLUE));
            super.appendHoverText(stack, context, display, lines, flag);
        }
    }

    static Identifier id(String path) { return Identifier.fromNamespaceAndPath("eternia", path); }
    static TagKey<Item> tag(String path) { return TagKey.create(Registries.ITEM, id(path)); }
    private static TagKey<Item> repairs(String set) { return tag("repairs/" + set); }
    private static ResourceKey<net.minecraft.world.item.equipment.EquipmentAsset> asset(String set) { return ResourceKey.create(EquipmentAssets.ROOT_ID, id(set)); }

    /** Everything this package adds, board first: the creative tab's order. */
    static List<Item> all() {
        var out = new ArrayList<Item>();
        out.add(BOARD_ITEM.get());
        out.add(Ravens.WHISTLE.get());
        GEAR.values().forEach(i -> out.add(i.get()));
        Fieldcraft.ITEMS.values().forEach(i -> out.add(i.get()));
        Parts.ITEMS.values().forEach(i -> out.add(i.get()));
        return out;
    }

    public static void register(IEventBus bus) {
        Ravens.register(bus);   // before the item registry closes: it adds the whistle
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TABS.register("hunting", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.eternia.hunting"))
            .icon(() -> new ItemStack(Parts.ITEMS.get("barkmaul_hide").get()))
            .displayItems((params, out) -> all().forEach(out::accept)).build());
        TABS.register(bus);
        Bounties.register(bus);
        Fieldcraft.events(net.neoforged.neoforge.common.NeoForge.EVENT_BUS);
    }
}
