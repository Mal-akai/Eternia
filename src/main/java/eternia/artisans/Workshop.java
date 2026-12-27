package eternia.artisans;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.stream.Stream;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.*;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.common.crafting.*;
import net.neoforged.neoforge.registries.*;
import net.neoforged.bus.api.IEventBus;
import static eternia.artisans.Artisans.*;
import static eternia.artisans.Rules.*;

final class Workshop {
    static final DeferredRegister<CreativeModeTab> TABS=DeferredRegister.create(Registries.CREATIVE_MODE_TAB,ID);
    static final DeferredRegister<IngredientType<?>> TYPES=DeferredRegister.create(NeoForgeRegistries.Keys.INGREDIENT_TYPES,ID);
    static final DeferredHolder<IngredientType<?>,IngredientType<GemIngredient>> TYPE=TYPES.register("cut_gem",()->new IngredientType<>(GemIngredient.CODEC));
    static final DeferredBlock<Block> WHEEL=BLOCKS.registerBlock("obsidian_grindstone",Wheel::new,()->
        BlockBehaviour.Properties.of().strength(6,1200).requiresCorrectToolForDrops().noOcclusion().sound(SoundType.DEEPSLATE));
    static final DeferredItem<BlockItem> WHEEL_ITEM=ITEMS.registerSimpleBlockItem(WHEEL);
    static final DeferredItem<Item> DUST=ITEMS.registerSimpleItem("diamond_dust");
    static void register(IEventBus bus){
        Lapidary.register(bus);
        TABS.register("artisans",()->CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.eternia_artisans"))
            .icon(()->sample(5,false))
            .displayItems((params,out)->{
                out.accept(BOOK.get());
                out.accept(com.eternia.glory.GloryMod.GOD_COIN.get());
                out.accept(com.eternia.dungeons.DungeonItems.COMMON.get());
                out.accept(com.eternia.dungeons.DungeonItems.UNCOMMON.get());
                out.accept(com.eternia.dungeons.DungeonItems.RARE.get());
                out.accept(com.eternia.dungeons.DungeonItems.EPIC.get());
                out.accept(com.eternia.dungeons.DungeonItems.LEGENDARY.get());
                out.accept(WHEEL_ITEM.get());out.accept(DUST.get());
                for(var ink:Ink.ALL)out.accept(ink.get());out.accept(Runes.BOOKLET.get());out.accept(Runes.SCROLL.get());
                out.accept(BLOCK.get());
                for(int i=0;i<6;i++){
                    ItemStack stack=new ItemStack(BLOCK.get());
                    stack.set(DataComponents.BLOCK_STATE,BlockItemStateProperties.EMPTY.with(VEIN,i));
                    stack.set(DataComponents.CUSTOM_MODEL_DATA,new CustomModelData(java.util.List.of((float)(i+1)),java.util.List.of(),java.util.List.of(),java.util.List.of()));
                    stack.set(DataComponents.CUSTOM_NAME,Component.literal(NAME[i]+" Mana Crystal Deposit").withColor(COLOR[i]));
                    out.accept(stack);
                }
                for(int t=0;t<7;t++)out.accept(sample(t,true));
                for(int t=0;t<7;t++)for(int bp:new int[]{1000,5000,7500,10000})
                    out.accept(Lapidary.cut(t,LIMIT[t+1],bp));
                for(var dust:Lapidary.POWDER)out.accept(dust.get());
                out.accept(Lapidary.HELM.get());out.accept(Lapidary.LENS.get());
                out.accept(eternia.forging.Forging.MAGISTEEL.get());out.accept(eternia.forging.Forging.PURE.get());
                out.accept(eternia.forging.Forging.ORICHALCUM.get());out.accept(eternia.forging.Forging.ADAMANTITE.get());
                out.accept(eternia.forging.Forging.HIIHIIROKANE.get());out.accept(eternia.forging.Forging.HILT.get());
                out.accept(eternia.forging.Forging.ADAMANTITE_BLADE.get());out.accept(eternia.forging.Forging.HIIHIIROKANE_BLADE.get());
            }).build());
        TYPES.register(bus);TABS.register(bus);
    }
    static ItemStack sample(int t,boolean raw){
        return example(t,raw,LIMIT[t+1]);
    }
    static ItemStack example(int t,boolean raw,int energy){
        return raw?Lapidary.raw(t,energy):Lapidary.cut(t,energy,10000);
    }
    record GemIngredient(int tier,int min,int max) implements ICustomIngredient {
        static final MapCodec<GemIngredient> CODEC=RecordCodecBuilder.mapCodec(b->b.group(
            Codec.intRange(0,6).fieldOf("tier").forGetter(GemIngredient::tier),
            Codec.intRange(1,10000000).optionalFieldOf("min_energy",1).forGetter(GemIngredient::min),
            Codec.intRange(1,10000000).optionalFieldOf("max_energy",10000000).forGetter(GemIngredient::max)
        ).apply(b,GemIngredient::new));
        public boolean test(ItemStack stack){
            if(!stack.is(GEM.get()))return false;
            CompoundTag d=tag(stack);
            return d.contains("tier")&&d.contains("quality")&&Pockets.accepts(tier,d.getIntOr("tier",0),d.getIntOr("mp",0),min,max);
        }
        public Stream<net.minecraft.core.Holder<Item>> items(){return Stream.of(GEM.get().builtInRegistryHolder());}
        public Stream<ItemStack> getItems(){
            return Stream.of(example(tier,false,Math.max(min,Math.min(max,LIMIT[tier+1]))));
        }
        public boolean isSimple(){return false;}
        public IngredientType<?> getType(){return TYPE.get();}
    }
    static class Wheel extends Block {
        Wheel(Properties p){super(p);}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
            b.add(BlockStateProperties.HORIZONTAL_FACING);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx){
            return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,ctx.getHorizontalDirection().getOpposite());
        }
        @Override protected VoxelShape getShape(BlockState s,BlockGetter level,BlockPos pos,CollisionContext ctx){
            return box(1,0,1,15,16,15);
        }
    }
}
