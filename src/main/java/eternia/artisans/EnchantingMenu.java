package eternia.artisans;

import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.registries.*;

/** The enchanting table's two slots, item and ink, above the player's inventory. */
final class EnchantingMenu extends AbstractContainerMenu {
    static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,Artisans.ID);
    static final DeferredHolder<MenuType<?>,MenuType<EnchantingMenu>> TYPE=MENUS.register("enchanting",
        ()->new MenuType<>((id,inv)->new EnchantingMenu(id,inv,ContainerLevelAccess.NULL),FeatureFlags.VANILLA_SET));
    static final int INVENTORY_X=8,INVENTORY_Y=138;

    private final SimpleContainer held=new SimpleContainer(2);
    private final ContainerLevelAccess access;
    EnchantingMenu(int id,Inventory inventory,ContainerLevelAccess access){
        super(TYPE.get(),id);this.access=access;
        addSlot(new Slot(held,0,8,18){
            @Override public int getMaxStackSize(){return 1;}
            @Override public boolean mayPlace(ItemStack stack){return Enchanting.accepts(stack);}
        });
        addSlot(new Slot(held,1,30,18){
            @Override public boolean mayPlace(ItemStack stack){return Ink.tier(stack)>=0;}
        });
        addStandardInventorySlots(inventory,INVENTORY_X,INVENTORY_Y);
    }
    ItemStack item(){return held.getItem(0);}
    ItemStack ink(){return held.getItem(1);}
    List<Enchanting.Row> rows(Player p,boolean monarch){return Enchanting.rows(p.registryAccess(),item(),Ink.tier(ink()),monarch);}

    void write(ServerPlayer p,String key,int[] stroke){
        var out=Enchanting.write(p,item(),ink(),key,stroke);
        if(out==null)return;
        held.setItem(0,out);
        if(ink().isEmpty())held.setItem(1,ItemStack.EMPTY);
        access.execute((level,pos)->{
            Artisans.burst(p,pos,true);
            level.playSound(null,pos,SoundEvents.ENCHANTMENT_TABLE_USE,SoundSource.BLOCKS,1,.95f);
        });
        broadcastChanges();
    }
    @Override public void removed(Player player){super.removed(player);access.execute((level,pos)->clearContainer(player,held));}
    @Override public boolean stillValid(Player player){return stillValid(access,player,Blocks.ENCHANTING_TABLE)||stillValid(access,player,eternia.forging.Stations.engraver());}
    @Override public ItemStack quickMoveStack(Player player,int index){
        var slot=slots.get(index);
        if(!slot.hasItem())return ItemStack.EMPTY;
        var stack=slot.getItem();var was=stack.copy();
        if(index<2){if(!moveItemStackTo(stack,2,slots.size(),true))return ItemStack.EMPTY;}
        else if(!moveItemStackTo(stack,Ink.tier(stack)>=0?1:0,Ink.tier(stack)>=0?2:1,false))return ItemStack.EMPTY;
        if(stack.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();
        if(stack.getCount()==was.getCount())return ItemStack.EMPTY;
        slot.onTake(player,stack);
        return was;
    }

    /** The finished pattern, sent by the screen: which line of the list, and the stroke as {@link Glyph#pack} makes it. */
    record Write(int menu,String key,int[] stroke) implements CustomPacketPayload {
        static final Type<Write> TYPE=new Type<>(Identifier.fromNamespaceAndPath(Artisans.ID,"enchant"));
        static final StreamCodec<RegistryFriendlyByteBuf,Write> CODEC=StreamCodec.of(
            (b,w)->{b.writeVarInt(w.menu);b.writeUtf(w.key,128);for(int i=0;i<6;i++)b.writeInt(w.stroke[i]);},
            b->{int menu=b.readVarInt();String key=b.readUtf(128);int[] stroke=new int[6];for(int i=0;i<6;i++)stroke[i]=b.readInt();return new Write(menu,key,stroke);});
        @Override public Type<Write> type(){return TYPE;}
        static void receive(Write w,net.neoforged.neoforge.network.handling.IPayloadContext c){
            if(c.player() instanceof ServerPlayer p&&p.isAlive()&&!p.isSpectator()&&p.containerMenu instanceof EnchantingMenu m&&m.containerId==w.menu&&m.stillValid(p))m.write(p,w.key,w.stroke);
        }
    }
}
