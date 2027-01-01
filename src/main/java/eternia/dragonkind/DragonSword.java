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
import net.minecraft.resources.Identifier;
import net.minecraft.core.particles.ParticleTypes;
import eternia.power.Element;
final class DragonSword extends Item implements eternia.combat.SwordPower {
    private final String species;
    DragonSword(Item.Properties p,String species) {
        super(p.sword(net.minecraft.world.item.ToolMaterial.NETHERITE,10,-2.8F).rarity(Rarity.EPIC).fireResistant()
            .attributes(stats(species)));
        this.species=species;
    }
    private static net.minecraft.world.item.component.ItemAttributeModifiers stats(String id){
        return Kit.melee(10, -2.8F)
            .withModifierAdded(eternia.power.Stats.CRIT_CHANCE,
                new AttributeModifier(Identifier.fromNamespaceAndPath(Dragonkind.ID,"fang_crit"),id.equals("inferno")?18:12,AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND)
            .withModifierAdded(eternia.power.Stats.ACCURACY,
                new AttributeModifier(Identifier.fromNamespaceAndPath(Dragonkind.ID,"fang_precision"),id.equals("tempest")?36:18,AttributeModifier.Operation.ADD_VALUE),EquipmentSlotGroup.MAINHAND);
    }
    private static boolean foe(Player p,LivingEntity target){
        return target!=p&&target.isAlive()&&!target.isSpectator()&&!p.isAlliedTo(target)
            &&!(target instanceof net.minecraft.world.entity.TamableAnimal pet&&pet.isOwnedBy(p))
            &&(!(target instanceof Player q)||!q.isCreative()&&p.canHarmPlayer(q))&&p.hasLineOfSight(target);
    }
    /** Sneaking raises the blade against arrows instead, unless a dragon shield in the off hand already uses that. */
    @Override public boolean powerOnUse(Player p){
        return !p.isShiftKeyDown()||p.getOffhandItem().getItem() instanceof net.minecraft.world.item.ShieldItem;
    }
    @Override public InteractionResult use(Level level,Player p,InteractionHand hand){
        if(hand==InteractionHand.MAIN_HAND&&!powerOnUse(p))return super.use(level,p,hand);
        var stack=p.getItemInHand(hand);
        if(p.getOffhandItem().getItem() instanceof net.minecraft.world.item.ShieldItem&&!p.isShiftKeyDown())return InteractionResult.PASS;
        if(hand!=InteractionHand.MAIN_HAND||p.isSpectator()||p.getCooldowns().isOnCooldown(new ItemStack(this)))return InteractionResult.FAIL;
        if(!(level instanceof ServerLevel world))return InteractionResult.SUCCESS;
        long now=world.getGameTime();
        long remaining=p.getPersistentData().getLongOr("DragonkindCastUntil",0L)-now;
        if(remaining>0&&remaining<=240)return InteractionResult.FAIL;
        boolean full=equipped(p);
        var existence=eternia.power.Vitals.of(p);
        if(!p.isCreative()&&(existence==null||!Combat.affordable(existence.mana(),full))){
            p.sendOverlayMessage(Component.literal("Requires "+Combat.cost(full)+" MP"));
            return InteractionResult.FAIL;
        }
        if(p instanceof net.minecraft.server.level.ServerPlayer fighter){
            String tired=eternia.combat.Clash.tired(fighter);
            if(tired!=null){p.sendOverlayMessage(Component.literal(tired));return InteractionResult.FAIL;}
            eternia.combat.Clash.cast(fighter);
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
        if(hits.isEmpty())return InteractionResult.FAIL;
        if(!p.isCreative()&&!eternia.power.Vitals.of(p).spendMana(Combat.cost(full)))
            return InteractionResult.FAIL;
        p.getPersistentData().putLong("DragonkindCastUntil",now+(full?160:240));
        for(var item:Engine.materials)if(item.get() instanceof DragonSword sword)p.getCooldowns().addCooldown(new ItemStack(sword),full?160:240);
        net.minecraft.core.particles.SimpleParticleType particle=sun?ParticleTypes.END_ROD:rock?ParticleTypes.CRIT:fire?ParticleTypes.FLAME:ice?ParticleTypes.SNOWFLAKE:storm?ParticleTypes.CLOUD:ParticleTypes.REVERSE_PORTAL;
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
            {var t=eternia.power.Hit.of(src);
                t.resistBypass(1);
                t.barrierBypass(species.equals("withered")?2:1);
                t.element(sun?Element.LIGHT:rock?Element.EARTH:fire?Element.FIRE:ice?Element.WATER:storm?Element.WIND:Element.DARKNESS);
                if(storm)t.undodgeable();
                if(species.equals("withered"))t.spiritual();
            }
            float damage=(sun?25:rock?16:fire?22:ice?15:storm?21-n*2.3F:32)*(full?1.25F:1);
            n++;
            if(!Kit.hurt(e,src,(p instanceof net.minecraft.server.level.ServerPlayer by?eternia.progress.Might.later(by,e,damage):damage)*Resonance.contact(species,e)))continue;
            if(fire){
                e.setRemainingFireTicks(Math.max(180,e.getRemainingFireTicks()));
                Kit.knock(e,1.65,p.getX()-e.getX(),p.getZ()-e.getZ());
            }else if(ice){
                e.setTicksFrozen(Math.max(250,e.getTicksFrozen()));
                e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,65,4),p);
            }else if(sun){
                Armory.cleanse(p);e.addEffect(new MobEffectInstance(MobEffects.GLOWING,160,0),p);
            }else if(rock){
                e.push(0,-1,0);e.needsSync=true;e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,80,3),p);
            }else if(storm){
                Kit.knock(e,.65,p.getX()-e.getX(),p.getZ()-e.getZ());e.needsSync=true;
            }else{
                e.addEffect(new MobEffectInstance(MobEffects.WITHER,120,3),p);
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,100,2),p);
            }
        }
        world.playSound(null,p.blockPosition(),net.minecraft.sounds.SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(Dragonkind.ID,sun?"frost":rock?"gust":fire?"fire":ice?"frost":storm?"gust":"decay")),p.getSoundSource(),1.6F,1.14F);
        stack.hurtAndBreak(5,p,EquipmentSlot.MAINHAND);
        return InteractionResult.CONSUME;
    }
    private boolean equipped(LivingEntity user){return species.equals(suit(user));}
    static String suit(LivingEntity user){
        String set=null;
        int count=0;
        for(var armorSlot:java.util.List.of(net.minecraft.world.entity.EquipmentSlot.HEAD,net.minecraft.world.entity.EquipmentSlot.CHEST,net.minecraft.world.entity.EquipmentSlot.LEGS,net.minecraft.world.entity.EquipmentSlot.FEET)){ItemStack stack=user.getItemBySlot(armorSlot);
            if(!(stack.getItem() instanceof DragonArmor armor))return null;
            var key=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(armor);
            if(!key.getNamespace().equals(Dragonkind.ID))return null;
            String part=key.getPath().split("_",2)[0];
            if(set!=null&&!part.equals(set))return null;
            set=part;
            count++;
        }
        return count==4?set:null;
    }
    @Override public void hurtEnemy(ItemStack stack,LivingEntity target,LivingEntity attacker){
        super.hurtEnemy(stack,target,attacker);
        if(!attacker.level().isClientSide()&&Resonance.contact(species,target)>0){
            if(equipped(attacker)){
                switch(species){
                    case "light" -> {if(attacker instanceof Player p)Armory.cleanse(p);}
                    case "earth" -> attacker.addEffect(new MobEffectInstance(MobEffects.RESISTANCE,50,0));
                    case "inferno" -> attacker.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE,160,0),attacker);
                    case "glacial" -> attacker.addEffect(new MobEffectInstance(MobEffects.RESISTANCE,60,0),attacker);
                    case "tempest" -> attacker.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,60,0),attacker);
                    case "withered" -> target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,80,1),attacker);
                }
            }
            switch(species){
                case "earth" -> target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,50,2));
                case "light" -> target.addEffect(new MobEffectInstance(MobEffects.GLOWING,100,0));
                case "inferno" -> target.setRemainingFireTicks(Math.max(160,target.getRemainingFireTicks()));
                case "glacial" -> target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,100,2),attacker);
                case "withered" -> target.addEffect(new MobEffectInstance(MobEffects.WITHER,100,2),attacker);
                default -> attacker.addEffect(new MobEffectInstance(MobEffects.SPEED,80,1));
            }
        }
    }
    @Override public void appendHoverText(ItemStack stack,Item.TooltipContext ctx,net.minecraft.world.item.component.TooltipDisplay tooltipDisplay,java.util.function.Consumer<Component> tooltipOut,TooltipFlag flag){java.util.List<Component> lines=new Lines(tooltipOut);
        lines.add(Component.literal("Use • "+switch(species){
            case "light" -> "Radiance • three targets, 22 blocks";case "earth" -> "Grounding wave • 10 blocks";
            case "inferno" -> "Fire cone and knockback (16 blocks)";
            case "glacial" -> "Freezing shockwave (9 blocks)";
            case "tempest" -> "Chain gale • up to five targets";
            default -> "Spiritual strike • pierces barriers";
        }).withStyle(net.minecraft.ChatFormatting.GRAY));
        lines.add(Component.literal("Cast • full Tao affinity against dragons").withStyle(net.minecraft.ChatFormatting.AQUA));
        lines.add(Component.literal("400 MP • 12s shared cooldown").withStyle(net.minecraft.ChatFormatting.GRAY));
        lines.add(Component.literal("Sneak to cast while carrying a dragon shield").withStyle(net.minecraft.ChatFormatting.GRAY));
        lines.add(Component.literal("Full set • 280 MP, 8s, +25% cast damage").withStyle(net.minecraft.ChatFormatting.GRAY));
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
