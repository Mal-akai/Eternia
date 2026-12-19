package eternia.artisans;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.nbt.CompoundTag;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.*;

final class Body {
    static final String[] NAMES={"Movement speed","Jump strength","Melee strength","Armor","Knockback resistance","Mining speed","Tao sensitivity","Attack knockback"};
    static final String[] STEPS={"+5% speed","+0.04 jump","+0.5 damage","+1 armor","+5% resistance","+5% mining","+1 intake / s","+0.1 knockback"};
    static int rank(int mask,int i){return mask>>>(4*i)&15;}
    static int used(int mask){
        int sum=0;for(int i=0;i<NAMES.length;i++)sum+=rank(mask,i);return sum;
    }
    static boolean valid(int mask,int training,int max){
        if(Soul.used(training)+used(mask)>Soul.budget(max))return false;
        for(int i=0;i<NAMES.length;i++)if(rank(mask,i)>10)return false;
        return true;
    }
    static double healthBonus(int max){return (max-Tao.START)*0.02;}
    static void mod(ServerPlayer p,Holder<Attribute> attr,String name,double amount,AttributeModifier.Operation op){
        var instance=p.getAttribute(attr);if(instance==null)return;
        var id=Identifier.fromNamespaceAndPath("eternia",name);
        var existing=instance.getModifier(id);
        if(amount==0){if(existing!=null)instance.removeModifier(id);return;}
        if(existing!=null&&existing.amount()==amount&&existing.operation()==op)return;
        instance.addOrUpdateTransientModifier(new AttributeModifier(id,amount,op));
    }
    static void apply(ServerPlayer p,CompoundTag d){
        int mask=d.getIntOr("body",0),training=d.getIntOr("allocation",0),max=Tao.capacity(d.getIntOr("tao",0));
        if(!Cultivation.ranksValid(mask))mask=0;
        mod(p,Attributes.MAX_HEALTH,"tao_health",healthBonus(max),ADD_VALUE);
        mod(p,Attributes.MOVEMENT_SPEED,"tao_speed",rank(mask,0)*.05,ADD_MULTIPLIED_BASE);
        mod(p,Attributes.JUMP_STRENGTH,"tao_jump",rank(mask,1)*.04,ADD_VALUE);
        mod(p,Attributes.ATTACK_DAMAGE,"tao_strength",rank(mask,2)*.5,ADD_VALUE);
        mod(p,Attributes.ARMOR,"tao_armor",rank(mask,3),ADD_VALUE);
        mod(p,Attributes.KNOCKBACK_RESISTANCE,"tao_stability",rank(mask,4)*.05,ADD_VALUE);
        mod(p,Attributes.BLOCK_BREAK_SPEED,"tao_mining",rank(mask,5)*.05,ADD_MULTIPLIED_BASE);
        mod(p,Attributes.ATTACK_KNOCKBACK,"tao_impact",rank(mask,7)*.1,ADD_VALUE);
        if(p.getHealth()>p.getMaxHealth())p.setHealth(p.getMaxHealth());
    }
}
