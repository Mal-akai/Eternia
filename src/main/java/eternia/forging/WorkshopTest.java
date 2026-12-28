package eternia.forging;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import static eternia.forging.Smithing.*;

/** Dedicated launch test. Uses isolated inventories and a detached ledger. */
public final class WorkshopTest {
    private static void check(boolean ok,String msg){if(!ok)throw new IllegalStateException("Smithing: "+msg);}
    public static String test(ServerLevel world){
        var recipes=world.getServer().getRecipeManager();
        for(String key:Stations.ITEMS_BY_ID.keySet())
            check(recipes.byKey(ResourceKey.create(Registries.RECIPE,Smithy.id("workshop/"+key))).isPresent(),key);
        var in=new SimpleContainer(9);var out=new SimpleContainer(1);
        var ledger=new Heritage();
        in.setItem(0,new ItemStack(Items.RAW_IRON,10));
        in.setItem(1,new ItemStack(Items.COAL,2));
        out.setItem(0,new ItemStack(Items.IRON_INGOT,63));
        check(!Stations.cycle(in,out,false,ledger)&&in.getItem(0).getCount()==10&&in.getItem(1).getCount()==2,"overflow");
        out.clearContent();
        check(Stations.cycle(in,out,false,ledger)&&out.getItem(0).getCount()==8,"batch");
        check(Stations.cycle(in,out,false,ledger)&&out.getItem(0).getCount()==10&&in.isEmpty(),"remainder");
        for(int i=0;i<TOOLS.length;i++){
            var plan=Plan.parse(i+"000000");var sheet=new ItemStack(Items.PAPER);
            var d=new CompoundTag();d.putString("pattern",plan.code());sheet.set(DataComponents.CUSTOM_DATA,CustomData.of(d));
            in.setItem(0,sheet);in.setItem(1,new ItemStack(Items.COAL));in.setItem(2,new ItemStack(Items.IRON_INGOT,5));
            out.clearContent();
            check(!Stations.cycle(in,out,true,ledger)&&in.getItem(2).getCount()==5,"missing grip");
            in.setItem(3,new ItemStack(Items.OAK_PLANKS));
            check(Stations.cycle(in,out,true,ledger)&&!in.getItem(0).isEmpty()&&in.getItem(2).isEmpty(),"press");
            var item=out.getItem(0);
            check(plan.equals(Heritage.plan(item))&&item.getMaxDamage()==plan.life(60),"component round trip");
            if(i>=3)check(item.has(DataComponents.DYED_COLOR)&&item.has(DataComponents.EQUIPPABLE),"wearable");
            String serial=Heritage.read(item).getStringOr("smithId","");
            check(ledger.redeem(serial)&&!ledger.redeem(serial),"one salvage per item");
        }
        check(Heritage.rank(99)==0&&Heritage.rank(100)==1&&Heritage.rank(500)==2&&Heritage.rank(2000)==3,"growth");
        return "workshop OK: 11 recipes, 7 patterns, inventory conservation and salvage receipts";
    }
}
