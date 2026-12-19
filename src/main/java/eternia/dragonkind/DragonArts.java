package eternia.dragonkind;

import io.github.manasmods.tensura.ability.magic.Element;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.Holder;

final class DragonArts {
    static Element element(Signature art){
        return switch(art){
            case PYRE -> Element.FLAME;
            case WHITEOUT,UNDERTOW -> Element.WATER;
            case CYCLONE,CLAP -> Element.WIND;
            case DAWN -> Element.LIGHT;
            case ECLIPSE -> Element.DARKNESS;
            case FAULT -> Element.EARTH;
            // No exact element in the installed Tensura API.
            default -> Element.UNIDENTIFIED;
        };
    }
    static void apply(Signature art,InfernoDragon d,LivingEntity t,Vec3 center,float lost){
        Vec3 away=t.position().subtract(d.position()).multiply(1,0,1).normalize();
        switch(art){
            case PYRE -> {
                t.setRemainingFireTicks(Math.max(t.getRemainingFireTicks(),120+d.age*20));
                impulse(t,away.scale(.35).add(0,.64,0));
            }
            case ECLIPSE -> {
                debuff(d,t,MobEffects.BLINDNESS,65,0);
                d.heal(Math.min(lost*.25f,d.getMaxHealth()*.004f));
            }
            case DAWN -> {
                d.removeEffect(MobEffects.WITHER);d.removeEffect(MobEffects.POISON);
                d.removeEffect(MobEffects.WEAKNESS);
                debuff(d,t,MobEffects.GLOWING,160,0);debuff(d,t,MobEffects.WEAKNESS,90,2);
            }
            case FAULT -> {
                t.setDeltaMovement(t.getDeltaMovement().multiply(.2,0,.2).add(0,-1.35,0));
                t.hurtMarked=true;debuff(d,t,MobEffects.MOVEMENT_SLOWDOWN,70,3);
            }
            case CYCLONE -> {
                Vec3 pull=center.subtract(t.position()).multiply(1,0,1).normalize();
                impulse(t,pull.scale(.75).add(0,.97,0));
            }
            case UNDERTOW -> {
                t.clearFire();impulse(t,away.scale(-1.32).add(0,-.43,0));
                debuff(d,t,MobEffects.MOVEMENT_SLOWDOWN,60,1);
            }
            case WHITEOUT -> {
                impulse(t,away.scale(-.55));
                t.setTicksFrozen(Math.max(t.getTicksFrozen(),260));
                debuff(d,t,MobEffects.MOVEMENT_SLOWDOWN,70,4);
            }
            case ARC -> {
                debuff(d,t,MobEffects.MOVEMENT_SLOWDOWN,25,5);
                debuff(d,t,MobEffects.GLOWING,60,0);
            }
            case CLAP -> {
                impulse(t,away.scale(1.65).add(0,.35,0));
                debuff(d,t,MobEffects.DIG_SLOWDOWN,80,2);
            }
            case ETCH -> {
                debuff(d,t,MobEffects.WEAKNESS,130,3);
                for(var slot:net.minecraft.world.entity.EquipmentSlot.values())
                    if(slot.getType()==net.minecraft.world.entity.EquipmentSlot.Type.HUMANOID_ARMOR)
                        t.getItemBySlot(slot).hurtAndBreak(2+d.age,t,slot);
            }
            case MIRAGE -> {
                debuff(d,t,MobEffects.DARKNESS,90,0);
                debuff(d,t,MobEffects.CONFUSION,110,0);
            }
            case BLOOM -> {
                debuff(d,t,MobEffects.POISON,160,2);debuff(d,t,MobEffects.HUNGER,160,3);
            }
        }
    }
    private static void impulse(LivingEntity t,Vec3 push){
        t.push(push.x,push.y,push.z);t.hurtMarked=true;
    }
    private static void debuff(InfernoDragon d,LivingEntity t,Holder<MobEffect> effect,int duration,int level){
        t.addEffect(new MobEffectInstance(effect,duration,level),d);
    }
}
