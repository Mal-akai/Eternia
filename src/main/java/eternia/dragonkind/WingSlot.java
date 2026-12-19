package eternia.dragonkind;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** One active pair. Wings are worn in the chest slot until native accessory slots exist. Only the three glide checks receive a substituted stack. */
public final class WingSlot {
    private static final boolean ENABLED=false;
    public static ItemStack glide(Object wearer,ItemStack chest){
        if(!(wearer instanceof Player player)||!ENABLED||chest.getItem() instanceof DragonWings)return chest;
        var back=Back.lookup(player,false);
        return back.isEmpty()?chest:back;
    }
    static ItemStack equipped(Player p){return glide(p,p.getItemBySlot(EquipmentSlot.CHEST));}
    static boolean visible(Player p){
        return p.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof DragonWings
            ||ENABLED&&!Back.lookup(p,true).isEmpty();
    }
    /** Back slot. Curios is gone; Eternia's own accessory slots will plug in here. Until then wings go in the chest slot. */
    private static final class Back {
        static ItemStack lookup(Player p,boolean rendering){return ItemStack.EMPTY;}
    }
}
