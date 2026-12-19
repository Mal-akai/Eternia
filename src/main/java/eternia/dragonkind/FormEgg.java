package eternia.dragonkind;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;
import java.util.List;

final class FormEgg extends Item {
    private final String type;
    private final int stage;
    private final boolean female;
    FormEgg(String type,int stage,boolean female){
        super(new Properties().stacksTo(1));this.type=type;this.stage=stage;this.female=female;
    }
    static void register(){
        for(String species:Profiles.SPECIES){
            Engine.eggs.put(species+"_nest",Engine.ITEMS.register(species+"_nest_egg",()->new Item(new Item.Properties().stacksTo(1)){
                @Override public InteractionResult useOn(UseOnContext c){return Ecology.placeEgg(c,species);}
                @Override public Component getName(ItemStack s){return WingPresentation.tint(Component.translatable(getDescriptionId(s)),species); }
                @Override public void appendHoverText(ItemStack s,Item.TooltipContext t,net.minecraft.world.item.component.TooltipDisplay tooltipDisplay,java.util.function.Consumer<Component> tooltipOut,TooltipFlag f){java.util.List<Component> l=new Sink(tooltipOut);
                    l.add(WingPresentation.muted(Component.translatable("egg.eternia_dragonkind."+species+".lore")).withStyle(net.minecraft.ChatFormatting.ITALIC));
                }
            }));
        }
        for(String type:Profiles.SPECIES)for(int i=0;i<5;i++)for(boolean female:new boolean[]{false,true}){
            int stage=i;
            String key=type+(female?"_female_":"_male_")+Profiles.AGES.get(i);
            Engine.eggs.put(key,Engine.ITEMS.register(key+"_egg",()->new FormEgg(type,stage,female)));
        }
    }
    @Override public Component getName(ItemStack stack){return WingPresentation.tint(Component.translatable(getDescriptionId(stack)),type);}
    @Override public void appendHoverText(ItemStack stack,Item.TooltipContext ctx,net.minecraft.world.item.component.TooltipDisplay tooltipDisplay,java.util.function.Consumer<Component> tooltipOut,TooltipFlag flag){java.util.List<Component> lines=new Sink(tooltipOut);
        
    }
    @Override public InteractionResult useOn(UseOnContext ctx){
        return spawn(ctx,type,stage,female);
    }
    static InteractionResult spawn(UseOnContext ctx,String id,int stage,Boolean sex){
        var player=ctx.getPlayer();
        if(player==null||!player.isCreative())return InteractionResult.FAIL;
        if(!(ctx.getLevel() instanceof ServerLevel w))return InteractionResult.SUCCESS;
        var pos=new net.minecraft.world.item.context.BlockPlaceContext(ctx).getClickedPos();
        if(!Profiles.live.containsKey(id)||!w.mayInteract(player,pos)||!player.mayUseItemAt(pos,ctx.getClickedFace(),ctx.getItemInHand()))return InteractionResult.FAIL;
        var tag=new net.minecraft.nbt.CompoundTag();tag.putBoolean("test",true);
        if(sex!=null)tag.putBoolean("female",sex);
        if(Ecology.born(w,pos,id,stage,tag)==null){
            player.sendOverlayMessage(Component.literal("Clear more space for this dragon."));
            return InteractionResult.FAIL;
        }
        return InteractionResult.CONSUME;
    }
}
