package eternia.dragonkind;

import net.minecraft.world.item.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.network.chat.Component;
import java.util.List;

import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.particles.ParticleTypes;
import io.github.manasmods.tensura.ability.magic.Element;
final class DragonSword extends SwordItem {
    private final String species;
    DragonSword(String species) {
        super(Tiers.NETHERITE,new Item.Properties().rarity(Rarity.EPIC).fireResistant()
            .attributes(stats(species)));
        this.species=species;
    }
    private static net.minecraft.world.item.component.ItemAttributeModifiers stats(String id){
        return SwordItem.createAttributes(Tiers.NETHERITE, 102, -2.8F)
            .withModifierAdded(io.github.manasmods.manascore.attribute.api.ManasCoreAttributes.CRITICAL_ATTACK_CHANCE,
                new AttributeModifier(ResourceLocation.fromNamespaceAndPath(Dragonkind.ID,"fang_crit"),id.equals("inferno")?18:12,AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND)
            .withModifierAdded(io.github.manasmods.tensura.registry.attribute.TensuraAttributes.DODGE_NEGATE_CHANCE,
                new AttributeModifier(ResourceLocation.fromNamespaceAndPath(Dragonkind.ID,"fang_precision"),id.equals("tempest")?36:18,AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND);
    }
    private static boolean foe(Player p,LivingEntity target){
        return target!=p&&target.isAlive()&&!target.isSpectator()&&!p.isAlliedTo(target)
            &&!(target instanceof net.minecraft.world.entity.TamableAnimal pet&&pet.isOwnedBy(p))
            &&(!(target instanceof Player q)||!q.isCreative()&&p.canHarmPlayer(q))&&p.hasLineOfSight(target);
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player p,InteractionHand hand){
        var stack=p.getItemInHand(hand);
        if(p.getOffhandItem().getItem() instanceof Armory.Guard&&!p.isShiftKeyDown())return InteractionResultHolder.pass(stack);
        if(hand!=InteractionHand.MAIN_HAND||p.isSpectator()||p.getCooldowns().isOnCooldown(this))return InteractionResultHolder.fail(stack);
        if(!(level instanceof ServerLevel world))return InteractionResultHolder.success(stack);
        long now=world.getGameTime();
        long remaining=p.getPersistentData().getLong("DragonkindCastUntil")-now;
        if(remaining>0&&remaining<=240)return InteractionResultHolder.fail(stack);
        boolean full=equipped(p);
        var existence=io.github.manasmods.tensura.storage.TensuraStorages.getExistenceFrom(p);
        if(!p.isCreative()&&(existence==null||!Combat.affordable(existence.getMagicule(),full))){
            p.displayClientMessage(Component.literal("Requires "+Combat.cost(full)+" MP"),true);
            return InteractionResultHolder.fail(stack);
        }
        boolean sun=species.equals("light"),rock=species.equals("earth");
        boolean fire=species.equals("inferno"),storm=species.equals("tempest"),ice=species.equals("glacial");
        int range=sun?22:rock?10:ice?9:storm?20:fire?16:14;
        Vec3 origin=p.getEyePosition(),dir=p.getLookAngle();
        var targets=new java.util.ArrayList<>(world.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(range),
            e->p.distanceToSqr(e)<=range*range&&foe(p,e)&&Resonance.contact(species,e)>0));
        targets.sort(java.util.Comparator.comparingDouble(e->p.distanceToSqr(e)));
        var hits=new java.util.ArrayList<LivingEntity>();
        for(var e:targets){
            Vec3 delta=e.getEyePosition().subtract(origin);
            if(rock||ice||delta.normalize().dot(dir)>(fire?.81:.93))hits.add(e);
            if(hits.size()>=(rock?8:sun?3:ice?10:fire?8:1))break;
        }
        if(storm&&!hits.isEmpty()){
            while(hits.size()<5){
                LivingEntity last=hits.getLast(),next=null;
                for(var e:targets)if(!hits.contains(e)&&last.distanceToSqr(e)<49&&last.hasLineOfSight(e)
                    &&(next==null||last.distanceToSqr(e)<last.distanceToSqr(next)))next=e;
                if(next==null)break;
                hits.add(next);
            }
        }
        if(hits.isEmpty())return InteractionResultHolder.fail(stack);
        if(!p.isCreative()&&io.github.manasmods.tensura.util.EnergyHelper.isOutOfMagiculeConsuming(p,Combat.cost(full))>0)
            return InteractionResultHolder.fail(stack);
        p.getPersistentData().putLong("DragonkindCastUntil",now+(full?160:240));
        for(var item:Engine.materials)if(item.get() instanceof DragonSword sword)p.getCooldowns().addCooldown(sword,full?160:240);
        var particle=sun?ParticleTypes.END_ROD:rock?ParticleTypes.CRIT:fire?ParticleTypes.FLAME:ice?ParticleTypes.SNOWFLAKE:storm?ParticleTypes.CLOUD:ParticleTypes.DRAGON_BREATH;
        Vec3 start=origin;
        int n=0;
        for(var e:hits){
            Vec3 end=e.getEyePosition();
            for(int i=1;i<=9;i++){
                Vec3 q=start.lerp(end,i/9.);
                world.sendParticles(particle,q.x,q.y,q.z,3,.16,.16,.16,.028);
            }
            if(storm)start=end;
            var src=p.damageSources().playerAttack(p);
            if((Object)src instanceof io.github.manasmods.tensura.damage.TensuraDamageSource t){
                t.tensura$setResistanceBypassLevel(1);
                t.tensura$setBarrierBypassLevel(species.equals("withered")?2:1);
                t.tensura$setElement(sun?Element.LIGHT:rock?Element.EARTH:fire?Element.FLAME:ice?Element.WATER:storm?Element.WIND:Element.DARKNESS);
                if(storm)t.tensura$setDodgeBypass();
                if(species.equals("withered"))t.tensura$setSpiritual();
            }
            float damage=(sun?380:rock?240:fire?330:ice?220:storm?320-n*35:480)*(full?1.25F:1);
            n++;
            if(!e.hurt(src,damage*Resonance.contact(species,e)))continue;
            if(fire){
                e.setRemainingFireTicks(Math.max(180,e.getRemainingFireTicks()));
                e.knockback(1.65,p.getX()-e.getX(),p.getZ()-e.getZ());
            }else if(ice){
                e.setTicksFrozen(Math.max(250,e.getTicksFrozen()));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,65,4),p);
            }else if(sun){
                Armory.cleanse(p);e.addEffect(new MobEffectInstance(MobEffects.GLOWING,160,0),p);
            }else if(rock){
                e.push(0,-1,0);e.hurtMarked=true;e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,80,3),p);
            }else if(storm){
                e.knockback(.65,p.getX()-e.getX(),p.getZ()-e.getZ());e.hurtMarked=true;
            }else{
                e.addEffect(new MobEffectInstance(MobEffects.WITHER,120,3),p);
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,100,2),p);
            }
        }
        world.playSound(null,p.blockPosition(),net.minecraft.sounds.SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(Dragonkind.ID,sun?"frost":rock?"gust":fire?"fire":ice?"frost":storm?"gust":"decay")),p.getSoundSource(),1.6F,1.14F);
        stack.hurtAndBreak(5,p,EquipmentSlot.MAINHAND);
        return InteractionResultHolder.consume(stack);
    }
    private boolean equipped(LivingEntity user){return species.equals(suit(user));}
    static String suit(LivingEntity user){
        String set=null;
        int count=0;
        for(ItemStack stack:user.getArmorSlots()){
            if(!(stack.getItem() instanceof ArmorItem armor))return null;
            var key=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(armor);
            if(!key.getNamespace().equals(Dragonkind.ID))return null;
            String part=key.getPath().split("_",2)[0];
            if(set!=null&&!part.equals(set))return null;
            set=part;
            count++;
        }
        return count==4?set:null;
    }
    @Override public boolean hurtEnemy(ItemStack stack,LivingEntity target,LivingEntity attacker){
        boolean result=super.hurtEnemy(stack,target,attacker);
        if(result&&!attacker.level().isClientSide&&Resonance.contact(species,target)>0){
            if(equipped(attacker)){
                switch(species){
                    case "light" -> {if(attacker instanceof Player p)Armory.cleanse(p);}
                    case "earth" -> attacker.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,50,0));
                    case "inferno" -> attacker.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE,160,0),attacker);
                    case "glacial" -> attacker.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,60,0),attacker);
                    case "tempest" -> attacker.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,60,0),attacker);
                    case "withered" -> target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,80,1),attacker);
                }
            }
            switch(species){
                case "earth" -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,50,2));
                case "light" -> target.addEffect(new MobEffectInstance(MobEffects.GLOWING,100,0));
                case "inferno" -> target.setRemainingFireTicks(Math.max(160,target.getRemainingFireTicks()));
                case "glacial" -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,100,2),attacker);
                case "withered" -> target.addEffect(new MobEffectInstance(MobEffects.WITHER,100,2),attacker);
                default -> attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,80,1));
            }
        }
        return result;
    }
    @Override public void appendHoverText(ItemStack stack,Item.TooltipContext ctx,List<Component> lines,TooltipFlag flag){
        super.appendHoverText(stack,ctx,lines,flag);
        lines.add(Component.literal("Use • "+switch(species){
            case "light" -> "Radiance • three targets, 22 blocks";case "earth" -> "Grounding wave • 10 blocks";
            case "inferno" -> "Fire cone and knockback (16 blocks)";
            case "glacial" -> "Freezing shockwave (9 blocks)";
            case "tempest" -> "Chain gale • up to five targets";
            default -> "Spiritual strike • pierces barriers";
        }).withStyle(net.minecraft.ChatFormatting.GRAY));
        lines.add(Component.literal("Cast • full Tao affinity against dragons").withStyle(net.minecraft.ChatFormatting.AQUA));
        lines.add(Component.literal("5,000 MP • 12s shared cooldown").withStyle(net.minecraft.ChatFormatting.GRAY));
        lines.add(Component.literal("Sneak to cast while carrying a dragon shield").withStyle(net.minecraft.ChatFormatting.GRAY));
        lines.add(Component.literal("Full set • 3,500 MP, 8s, +25% cast damage").withStyle(net.minecraft.ChatFormatting.GRAY));
        lines.add(Component.literal("Full set on hit • "+switch(species){
            case "earth" -> "Resistance I (2.5s)";case "light" -> "Cleanse poison, weakness and Wither";
            case "inferno" -> "Fire Resistance (8s)";
            case "glacial" -> "Resistance I (3s)";
            case "tempest" -> "Slow Falling (3s)";
            default -> "Inflict Weakness II (4s)";
        }).withStyle(net.minecraft.ChatFormatting.GRAY));
        lines.add(Component.literal(switch(species){
            case "earth" -> "Slows enemies";case "light" -> "Reveals enemies";
            case "inferno" -> "Ignites struck enemies";
            case "glacial" -> "Slows struck enemies";
            case "withered" -> "Withers struck enemies";
            default -> "Grants speed on hit";
        }).withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
