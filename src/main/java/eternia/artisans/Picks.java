package eternia.artisans;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import java.util.List;

final class Picks {
    static final List<TagKey<Item>> OVERRIDE=List.of("wood","stone","iron","diamond","netherite").stream()
        .map(key->TagKey.create(Registries.ITEM,Identifier.fromNamespaceAndPath(Artisans.ID,"pickaxes/"+key))).toList();
    static int rank(ItemStack tool){
        for(int i=4;i>=0;i--)if(tool.is(OVERRIDE.get(i)))return i;
        if(!tool.is(ItemTags.PICKAXES))return -1;
        if(tool.is(Items.NETHERITE_PICKAXE))return 4;
        if(tool.is(Items.DIAMOND_PICKAXE))return 3;
        if(tool.is(Items.IRON_PICKAXE))return 2;
        if(tool.is(Items.STONE_PICKAXE))return 1;
        if(tool.is(Items.WOODEN_PICKAXE)||tool.is(Items.GOLDEN_PICKAXE))return 0;
        if(tool.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()))return 3;
        if(tool.isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()))return 2;
        if(tool.isCorrectToolForDrops(Blocks.IRON_ORE.defaultBlockState()))return 1;
        return 0;
    }
}
