package eternia.dragonkind;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** One active pair. Only the three glide checks receive a substituted stack. */
public final class WingSlot {
    private static final boolean ENABLED=net.neoforged.fml.ModList.get().isLoaded("curios");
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
    private static final class Back {
        static ItemStack lookup(Player p,boolean rendering){
            var inv=top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(p).orElse(null);
            if(inv==null)return ItemStack.EMPTY;
            var slots=inv.getStacksHandler("back").orElse(null);
            if(slots==null)return ItemStack.EMPTY;
            var items=slots.getStacks();
            for(int i=0;i<items.getSlots();i++){
                var stack=items.getStackInSlot(i);
                if(stack.getItem() instanceof DragonWings&&inv.isSlotActive("back",i)){
                    if(rendering&&i<slots.getRenders().size()&&!slots.getRenders().get(i))return ItemStack.EMPTY;
                    return stack;
                }
            }
            return ItemStack.EMPTY;
        }
    }
}
