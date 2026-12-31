package eternia.settle;

import java.util.List;
import java.util.Locale;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** The four things a City Store counts. A block of a building costs 1 of its kind, so a player never has to look for the one right plank. */
public enum Stuff {
    WOOD(64, 30, 5), STONE(64, 20, 5), FOOD(64, 60, 10), METAL(16, 60, 20);
    /** How much one order from Veyr brings, what it costs and what Veyr pays for as much, in copper. */
    public final int lot, buy, sell;
    Stuff(int lot, int buy, int sell) { this.lot = lot; this.buy = buy; this.sell = sell; }
    public String id() { return name().toLowerCase(Locale.ROOT); }
    public String title() { return name().charAt(0) + id().substring(1); }
    public Item icon() { return switch (this) { case WOOD -> Items.OAK_LOG; case STONE -> Items.COBBLESTONE; case FOOD -> Items.BREAD; case METAL -> Items.IRON_INGOT; }; }
    static Stuff of(String id) { for (var s : values()) if (s.id().equals(id)) return s; return null; }

    /** What the store gives back for a click: the item, and how much of the store one of them is. */
    int worth() { return this == WOOD ? 4 : this == FOOD ? 3 : 1; }

    private static final List<String> METALS = List.of("lantern", "iron_chain", "copper_chain", "iron_bars", "anvil", "cauldron", "bell", "rail", "hopper", "iron_door", "iron_trapdoor", "lightning_rod", "waxed_lightning_rod", "soul_lantern"),
        STONES = List.of("stone", "cobble", "brick", "deepslate", "terracotta", "andesite", "diorite", "granite", "tuff", "calcite", "mud", "glass", "furnace", "smoker", "basalt", "flower_pot", "potted_", "concrete", "candle", "amethyst_block"),
        WOODS = List.of("planks", "_log", "_wood", "wool", "carpet", "bed", "_fence", "trapdoor", "_door", "barrel", "bookshelf", "crafting_table", "lectern", "composter", "loom", "ladder", "torch", "campfire", "hay_block", "chest", "_table", "beehive", "bamboo", "_sign", "banner", "scaffolding", "_shelf", "note_block",
            "oak_", "spruce_", "birch_", "acacia_", "jungle_", "mangrove_", "cherry_", "poplar_");
    /** Blocks that name a cheap kind and are not cheap, or that would hold something. */
    private static final List<String> NEVER = List.of("redstone", "ender", "glowstone", "shulker", "command", "bedrock", "end_stone", "lodestone", "sandstone_ore", "_ore", "infested", "spawner", "gilded", "enchant", "respawn", "sapling", "pointed", "grindstone_", "budding", "suspicious", "trapped");

    /** What a block is built from; null for one that can't be built from the store. Second halves of doors and beds, plants and water are {@link #free}. */
    static Stuff of(BlockState s) {
        String id = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
        if (BuiltInRegistries.BLOCK.getKey(s.getBlock()).equals(BuiltInRegistries.BLOCK.getKey(Settle.STORE.get()))) return WOOD;
        if (!BuiltInRegistries.BLOCK.getKey(s.getBlock()).getNamespace().equals("minecraft") || NEVER.stream().anyMatch(id::contains)) return null;
        if (METALS.stream().anyMatch(id::equals) || id.equals("copper_lantern") || id.equals("smithing_table")) return METAL;
        // Copper that can't be melted back into ingots, so nobody mines a city for it.
        if (id.startsWith("waxed_") && (id.contains("cut_copper") || id.endsWith("copper_grate") || id.endsWith("copper_bulb"))) return METAL;
        if (id.equals("stonecutter") || id.equals("grindstone") || id.equals("gravel") || STONES.stream().anyMatch(id::contains)) return STONE;
        return WOODS.stream().anyMatch(id::contains) ? WOOD : null;
    }
    /** What a block is really worth, for whatever a player can build again and again and then take apart: the wand, copies and mending. */
    static int cost(BlockState s) {
        String id = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
        if (id.endsWith("anvil")) return 31;
        return switch (id) {
            case "hay_block" -> 18; case "bell" -> 24; case "cauldron" -> 7; case "hopper" -> 5; case "iron_trapdoor", "bookshelf", "amethyst_block" -> 4; case "iron_door", "iron_chain", "smithing_table" -> 2;
            default -> id.endsWith("copper_chest") ? 8 : id.endsWith("_wool") ? 3 : s.is(net.minecraft.tags.BlockTags.LOGS) ? 4 : 1; };
    }
    static boolean second(BlockState s) {
        return s.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && s.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER || s.hasProperty(BlockStateProperties.BED_PART) && s.getValue(BlockStateProperties.BED_PART) == BedPart.HEAD;
    }

    /** What an item in a player's hand is worth to the store: its kind, or null. */
    static Stuff of(ItemStack s) { return s.isEmpty() ? null : value(s) <= 0 ? null : s.has(DataComponents.FOOD) || crop(s) ? FOOD : s.is(ItemTags.LOGS) || s.is(ItemTags.PLANKS) ? WOOD : metal(s.getItem()) > 0 ? METAL : STONE; }
    /** How much of the store one of them is. 0 for what the store has no use for, such as anything named, enchanted or damaged. */
    static int value(ItemStack s) {
        if (s.isEmpty() || s.has(DataComponents.CUSTOM_NAME) || s.isDamageableItem() || s.isEnchanted()) return 0;
        if (s.is(ItemTags.LOGS)) return 4;
        if (s.is(ItemTags.PLANKS)) return 1;
        if (metal(s.getItem()) > 0) return metal(s.getItem());
        if (crop(s)) return s.is(Items.HAY_BLOCK) ? 9 : 1;
        var id = BuiltInRegistries.ITEM.getKey(s.getItem());
        if (s.has(DataComponents.FOOD)) return id.getNamespace().equals("minecraft") && s.getRarity().ordinal() == 0 && !id.getPath().contains("golden") && !id.getPath().contains("rotten") && !id.getPath().contains("spider") && !id.getPath().contains("poison") ? Math.max(1, s.get(DataComponents.FOOD).nutrition() / 2 + (s.is(Items.BREAD) ? 1 : 0)) : 0;
        return s.is(ItemTags.STONE_CRAFTING_MATERIALS) || s.is(Items.STONE) || s.is(Items.STONE_BRICKS) || s.is(Items.ANDESITE) || s.is(Items.GRANITE) || s.is(Items.DIORITE) || s.is(Items.SANDSTONE) || s.is(Items.TUFF) ? 1 : 0;
    }
    private static boolean crop(ItemStack s) { return s.is(Items.WHEAT) || s.is(Items.HAY_BLOCK); }
    private static int metal(Item i) { return i == Items.IRON_INGOT || i == Items.COPPER_INGOT || i == Items.RAW_IRON || i == Items.RAW_COPPER ? 1 : i == Items.IRON_BLOCK || i == Items.RAW_IRON_BLOCK ? 9 : 0; }
}
