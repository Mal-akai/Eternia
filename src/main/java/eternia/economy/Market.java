package eternia.economy;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/** Small travelling ordinary-goods merchant: limited stock, buys harvested goods and sells supplies. */
public final class Market {
    private Market(){}
    private static final String TAG="eternia_coin_market";
    static void register(){NeoForge.EVENT_BUS.addListener(Market::join);}
    private static void join(EntityJoinLevelEvent e){
        if(e.loadedFromDisk()||!(e.getLevel() instanceof ServerLevel l)||l.dimension()!=Level.OVERWORLD
            ||!(e.getEntity() instanceof AbstractVillager t)||t.getType()!=EntityTypes.WANDERING_TRADER
            ||t.entityTags().contains(TAG)||t.entityTags().contains("eternia_vesper")||l.getRandom().nextInt(4)!=0)return;
        outfit(t,"Travelling Coin Merchant");
    }
    public static void capitalShop(AbstractVillager t){outfit(t,"Capital Provisioner");}
    private static void outfit(AbstractVillager t,String name){
        t.addTag(TAG);t.setCustomName(Component.literal(name));t.setCustomNameVisible(true);
        var offers=t.getOffers();offers.clear();
        offer(offers,Items.WHEAT,16,Money.item(Money.Coin.SILVER),1,4);
        offer(offers,Items.RAW_COPPER,16,Money.item(Money.Coin.SILVER),1,4);
        offer(offers,Items.LEATHER,8,Money.item(Money.Coin.SILVER),2,4);
        offer(offers,Money.item(Money.Coin.SILVER),1,Items.BREAD,8,4);
        offer(offers,Money.item(Money.Coin.SILVER),2,Items.ARROW,32,4);
        offer(offers,Money.item(Money.Coin.SILVER),3,Items.IRON_PICKAXE,1,2);
    }
    private static void offer(net.minecraft.world.item.trading.MerchantOffers offers,Item cost,int n,Item goods,int count,int uses){
        offers.add(new MerchantOffer(new ItemCost(cost,n),new ItemStack(goods,count),uses,0,0f));
    }
}
