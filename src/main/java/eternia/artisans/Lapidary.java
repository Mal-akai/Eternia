package eternia.artisans;

import java.util.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.*;
import static eternia.artisans.Artisans.*;
import static eternia.artisans.Rules.*;

final class Lapidary {
    static final DeferredItem<Item> HELM=ITEMS.registerSimpleItem("miners_helmet",()->new Item.Properties().stacksTo(1).equippable(net.minecraft.world.entity.EquipmentSlot.HEAD));
    static final DeferredItem<Item> LENS=ITEMS.registerSimpleItem("lapidary_glasses",()->new Item.Properties().stacksTo(1).equippable(net.minecraft.world.entity.EquipmentSlot.HEAD));
    static final List<DeferredItem<Item>> POWDER=Arrays.stream(NAME)
        .map(n->ITEMS.registerSimpleItem(n.toLowerCase(Locale.ROOT)+"_mana_crystal_dust")).toList();
    static final DeferredRegister<RecipeSerializer<?>> RECIPES=DeferredRegister.create(Registries.RECIPE_SERIALIZER,ID);
    static final DeferredHolder<RecipeSerializer<?>,RecipeSerializer<Reform>> REFORM=
        RECIPES.register("reform",()->new RecipeSerializer<>(com.mojang.serialization.MapCodec.unit(Reform.ONE),net.minecraft.network.codec.StreamCodec.unit(Reform.ONE)));
    static void register(IEventBus bus){RECIPES.register(bus);}
    static boolean equipped(ServerPlayer p,boolean mining){
        // Worn on the head, or held in the offhand (until native accessory slots exist).
        var item=mining?HELM.get():LENS.get();
        return p.getOffhandItem().is(item)||p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(item);
    }
    static void give(ServerPlayer p,ItemStack stack){
        p.getInventory().add(stack);
        if(!stack.isEmpty())p.drop(stack,false,net.minecraft.util.Prediction.SERVER_ONLY);
    }
    static ItemStack raw(int tier,int potential){
        var result=new ItemStack(RAW.get());
        var data=new CompoundTag();data.putInt("tier",tier);data.putInt("potential",potential);
        label(result,data,NAME[tier]+" • Uncut crystal");
        return result;
    }
    static ItemStack cut(int tier,int potential,int bp){
        var result=new ItemStack(GEM.get());
        var data=new CompoundTag();data.putInt("tier",tier);data.putInt("potential",potential);
        int mp=capacity(potential,bp);
        data.putInt("mp",mp);data.putInt("quality",bp);
        label(result,data,NAME[tier]+" • "+grade(bp)+" • "+(bp%100==0?Integer.toString(bp/100):Double.toString(bp/100.0))+"% • "+mp+" energy");
        return result;
    }
    static final class Reform extends CustomRecipe {
        // One shared instance: the network codec only accepts the very object it was built with, so loading and
        // sending must use the same one (a fresh copy per load disconnected players on join; Noxys, 21 Dec 2026).
        static final Reform ONE=new Reform();
        Reform(){super();}
        public RecipeSerializer<Reform> getSerializer(){return REFORM.get();}
        public boolean canCraftInDimensions(int w,int h){return w*h>=2;}
        public boolean matches(CraftingInput in,Level level){return potentialOf(in)>0;}
        private int potentialOf(CraftingInput in){
            if(in.ingredientCount()!=2)return 0;
            int tier=-1,total=0;
            for(var item:in.items()){
                if(item.isEmpty())continue;
                if(!item.is(GEM.get()))return 0;
                var d=tag(item);int t=d.getIntOr("tier",0),mp=d.getIntOr("mp",0),q=d.getIntOr("quality",0);
                if(!d.contains("tier"))return 0;
                int base=recutBase(tier,t,mp,q,d.getIntOr("potential",0),d.getBooleanOr("drained",false));
                if(base==0)return 0;
                tier=t;total+=base;
            }
            return total/2;
        }
        public ItemStack assemble(CraftingInput in){
            int v=potentialOf(in);
            if(v>0)for(var i:in.items())if(!i.isEmpty())return raw(tag(i).getIntOr("tier",0),v);
            return ItemStack.EMPTY;
        }
    }
}
