package eternia.relics;

import eternia.power.Vfx.Theme;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The Sacred Relics: twelve weapons and treasures from real-world myth (GOD/Noxys, 24 Dec 2026: a fresh start; the old
 * relics were destroyed). Each has a passive and one power. Powers follow D&D magic items: a few charges that all come
 * back at dawn, and enemies roll a saving throw. What they do is in {@link RelicPowers}.
 * The six old relics keep their ids, so none vanish from a world, but they are now shattered remains.
 * PROVISIONAL BALANCE: all numbers are first playtest values.
 */
public final class SacredRelics {
    private SacredRelics() {}
    public static final String ID = "eternia_relics";
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    static final Map<String, DeferredItem<Item>> RELICS = new LinkedHashMap<>();
    static final Map<String, DeferredItem<Item>> SHATTERED = new LinkedHashMap<>();
    private static final DeferredItem<Item> CORE = ITEMS.registerSimpleItem("engraving_core", () -> new Item.Properties().rarity(Rarity.RARE));
    private static final DeferredItem<Item> GUARD = ITEMS.registerSimpleItem("relic_guard", () -> new Item.Properties().rarity(Rarity.RARE));

    /** damage and speed are attribute bonuses over a bare hand (1 damage, 4 speed). */
    record Spec(String id, String origin, Theme theme, double damage, double speed, double reach, double sweep, int charges, int cooldown,
                String passive, String power, String effect) {}

    static final List<Spec> STOCK = List.of(
        new Spec("mjolnir", "Norse • the hammer of Thor", Theme.LIGHTNING, 33, -3.1, 0, 0, 3, 100,
            "Blows arc lightning to two more foes", "Thunderclap", "Hurl it 30 blocks; lightning bursts where it lands, and it returns"),
        new Spec("gungnir", "Norse • the spear of Odin", Theme.LIGHT, 27, -2.75, 1.35, 0, 3, 80,
            "Its thrusts cannot be dodged", "Unerring Cast", "Strikes the foe you face within 40 blocks. It never misses"),
        new Spec("kusanagi", "Japanese • the grass-cutting sword", Theme.WIND, 23, -2.1, .15, .5, 3, 80,
            "Wide sweeping cuts", "Grass-Cutter", "A gale throws foes back, puts out your flames and turns fire on burning foes"),
        new Spec("ruyi_jingu_bang", "Chinese • the staff of Sun Wukong", Theme.PHYSICAL, 22, -2.2, .8, .3, 3, 240,
            "Heavy knocks", "Grow!", "Grows to 50 blocks for 10 seconds. Combat reach increases by 5 blocks, with wider sweeps"),
        new Spec("tyrfing", "Norse • the cursed sword", Theme.DARK, 34, -2.4, .25, .1, 3, 200,
            "Kills restore 4 health. Once it draws blood it must kill within 30 seconds, or it cuts you", "Blood Price", "Pay a fifth of your health; your next blow strikes twice as hard"),
        new Spec("carnwennan", "Welsh • the dagger of King Arthur", Theme.DARK, 15, -1.2, 0, 0, 3, 240,
            "Sneak Attack: +12 damage from behind, unseen or against the unaware", "Shroud of Shadow", "Vanish for 10 seconds, or until you strike"),
        new Spec("houyi_bow", "Chinese • the bow of Yi, who shot down nine suns", Theme.FIRE, 0, 0, 0, 0, 2, 200,
            "Its arrows burn and deal 10 more damage", "Nine Suns", "Up to nine foes in sight within 24 blocks are struck by falling fire"),
        new Spec("aegis", "Greek • the shield of Athena", Theme.EARTH, 0, 0, 0, 0, 2, 200,
            "+6 armour. Raise it (right-click) to stop blows, arrows and magic from the front", "Gorgon's Gaze", "Foes in front of you within 10 blocks turn to stone for 5 seconds"),
        new Spec("rod_of_asclepius", "Greek • the staff of the healer", Theme.HEALING, 11, -2.4, .3, 0, 3, 200,
            "Poison cannot hold you, and wounds slowly close", "Serpent's Mercy", "You and allies within 12 blocks recover 30% health and shed ailments"),
        new Spec("xiuhcoatl", "Aztec • the fire serpent of Huitzilopochtli", Theme.FIRE, 28, -2.6, .2, .1, 3, 100,
            "Sets foes ablaze", "Fire Serpent", "A serpent of flame burns everything in a 20-block line"),
        new Spec("zomorrodnegar", "Persian • the emerald-studded sword", Theme.LIGHT, 25, -2.2, .1, .3, 3, 160,
            "30% more damage to undead and demons; 30% less taken from magic", "Break the Spell", "Strips enchantments from foes within 10 blocks and ailments from allies"),
        new Spec("sharur", "Sumerian • the speaking mace of Ninurta", Theme.EARTH, 30, -2.9, .1, .2, 3, 120,
            "Warns you: anything hunting you within 24 blocks glows", "Smasher of Thousands", "Shatter the ground: foes within 7 blocks are hurt, launched and slowed"));

    private static final List<String> OLD = List.of("balmung", "durandal", "excalibur", "fragarach", "harpe", "gae_bolg");

    static Identifier key(String k) { return Identifier.fromNamespaceAndPath(ID, k); }

    private static ItemAttributeModifiers mods(Spec s) {
        var b = ItemAttributeModifiers.builder();
        if (s.id.equals("aegis")) return b
            .add(Attributes.ARMOR, new AttributeModifier(key("aegis_armor"), 6, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HAND)
            .add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(key("aegis_footing"), .3, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HAND).build();
        b.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, s.damage, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
         .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, s.speed, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        if (s.reach != 0) b.add(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(key("reach"), s.reach, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        if (s.sweep != 0) b.add(Attributes.SWEEPING_DAMAGE_RATIO, new AttributeModifier(key("sweep"), s.sweep, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        if (s.id.equals("ruyi_jingu_bang")) b.add(Attributes.ATTACK_KNOCKBACK, new AttributeModifier(key("knock"), 1, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        return b.build();
    }

    /** The relic this stack is, or null. */
    static Spec of(ItemStack stack) { return stack.getItem() instanceof Relic r ? r.spec() : null; }
    /** Normalized visual growth for the third-person hand only. The short clock
     * wraps every 4096 ticks so float model data stays precise on old worlds. */
    public static float staffGrowth(ItemStack stack, long tick, float partial) {
        if (!is(stack, "ruyi_jingu_bang")) return 0;
        var data = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA);
        if (data == null || data.floats().isEmpty()) return 0;
        if (data.floats().getFirst() == 2f) return 1;
        if (data.floats().getFirst() != 1f) return 0;
        if (data.floats().size() < 2) return 1;
        int end = data.floats().get(1).intValue();
        float remaining = ((end - tick + 2048) & 4095L) - 2048 - partial;
        float u = Math.clamp(Math.min(200 - remaining, remaining) / 12f, 0f, 1f);
        return u * u * (3 - 2 * u);
    }

    static boolean is(ItemStack stack, String id) { Spec s = of(stack); return s != null && s.id.equals(id); }

    interface Relic { Spec spec(); }

    /** Sneak and right-click calls on the relic's power. */
    private static InteractionResult invoke(Level level, Player player, InteractionHand hand, Spec spec) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
        if (player instanceof ServerPlayer p && !RelicPowers.use(p, stack, spec)) return InteractionResult.FAIL;
        return InteractionResult.SUCCESS;
    }

    private static void describe(Spec s, ItemStack stack, Consumer<Component> out) {
        out.accept(Component.literal(s.origin).withStyle(ChatFormatting.GOLD));
        out.accept(Component.literal(s.passive).withStyle(ChatFormatting.GRAY));
        out.accept(Component.literal(s.power + " ").withStyle(ChatFormatting.AQUA)
            .append(Component.literal("(sneak + right-click)").withStyle(ChatFormatting.DARK_AQUA)));
        out.accept(Component.literal(s.effect).withStyle(ChatFormatting.GRAY));
        if (s.id.equals("ruyi_jingu_bang"))
            out.accept(Component.literal("Look straight up and sneak + right-click to toggle display size for free.").withStyle(ChatFormatting.YELLOW));
        int left = RelicPowers.charges(stack, s);
        out.accept(Component.literal("◆".repeat(left) + "◇".repeat(s.charges - left)).withStyle(ChatFormatting.AQUA)
            .append(Component.literal(" charges, restored at dawn").withStyle(ChatFormatting.DARK_GRAY)));
    }

    private static final class RelicWeapon extends Item implements Relic, eternia.combat.SwordPower {
        private final Spec spec;
        RelicWeapon(Properties p, Spec s) {
            super(p.sword(ToolMaterial.NETHERITE, 0, 0).rarity(Rarity.EPIC).fireResistant().attributes(mods(s)));
            spec = s;
        }
        @Override public Spec spec() { return spec; }
        @Override public boolean powerOnUse(Player p) { return p.isSecondaryUseActive(); }
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            return player.isSecondaryUseActive() && hand == InteractionHand.MAIN_HAND ? invoke(level, player, hand, spec) : super.use(level, player, hand);
        }
        @Override public void inventoryTick(ItemStack stack, ServerLevel level, Entity holder, EquipmentSlot slot) {
            super.inventoryTick(stack, level, holder, slot);
            RelicPowers.carried(stack, spec, level, holder, slot);
        }
        @Override public void appendHoverText(ItemStack stack, TooltipContext c, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) { describe(spec, stack, out); }
    }

    /** Works from either hand, and blocks as {@link eternia.item.Shields#divine} says. */
    private static final class RelicShield extends ShieldItem implements Relic {
        private final Spec spec;
        RelicShield(Properties p, Spec s) {
            super(eternia.item.Shields.divine(p).durability(2400).enchantable(15).repairable(Items.NETHERITE_INGOT).rarity(Rarity.EPIC).fireResistant().attributes(mods(s)));
            spec = s;
        }
        @Override public Spec spec() { return spec; }
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            return player.isSecondaryUseActive() ? invoke(level, player, hand, spec) : super.use(level, player, hand);
        }
        @Override public ItemUseAnimation getUseAnimation(ItemStack stack) { return ItemUseAnimation.BLOCK; }
        @Override public int getUseDuration(ItemStack stack, LivingEntity user) { return 72000; }
        @Override public void inventoryTick(ItemStack stack, ServerLevel level, Entity holder, EquipmentSlot slot) {
            super.inventoryTick(stack, level, holder, slot);
            RelicPowers.carried(stack, spec, level, holder, slot);
        }
        @Override public void appendHoverText(ItemStack stack, TooltipContext c, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) { describe(spec, stack, out); }
    }

    private static final class RelicBow extends BowItem implements Relic {
        private final Spec spec;
        RelicBow(Properties p, Spec s) { super(p.durability(1600).enchantable(15).repairable(Items.NETHERITE_INGOT).rarity(Rarity.EPIC).fireResistant()); spec = s; }
        @Override public Spec spec() { return spec; }
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            return player.isSecondaryUseActive() && hand == InteractionHand.MAIN_HAND ? invoke(level, player, hand, spec) : super.use(level, player, hand);
        }
        @Override public void inventoryTick(ItemStack stack, ServerLevel level, Entity holder, EquipmentSlot slot) {
            super.inventoryTick(stack, level, holder, slot);
            RelicPowers.carried(stack, spec, level, holder, slot);
        }
        @Override public void appendHoverText(ItemStack stack, TooltipContext c, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) { describe(spec, stack, out); }
    }

    /** What is left of an old relic. Its engraving can still be salvaged. */
    private static final class Remains extends Item {
        Remains(Properties p) { super(p.stacksTo(1).rarity(Rarity.UNCOMMON).fireResistant()); }
        @Override public void appendHoverText(ItemStack stack, TooltipContext c, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
            out.accept(Component.literal("A relic of the old age, broken beyond mending").withStyle(ChatFormatting.GRAY));
            out.accept(Component.literal("Craft it alone to salvage an Engraving Core").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    public static void register(IEventBus bus) {
        for (Spec s : STOCK) RELICS.put(s.id, ITEMS.registerItem(s.id, p -> s.id.equals("houyi_bow") ? new RelicBow(p, s) : s.id.equals("aegis") ? new RelicShield(p, s) : new RelicWeapon(p, s)));
        for (String id : OLD) SHATTERED.put(id, ITEMS.registerItem(id, Remains::new));
        TABS.register("sacred_relics", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.eternia_relics.sacred_relics"))
            .icon(() -> new ItemStack(RELICS.get("mjolnir").get()))
            .displayItems((params, out) -> {
                RELICS.values().forEach(i -> out.accept(i.get()));
                out.accept(CORE.get()); out.accept(GUARD.get());
                SHATTERED.values().forEach(i -> out.accept(i.get()));
            }).build());
        ITEMS.register(bus); TABS.register(bus);
        RelicPowers.register();
    }
}
