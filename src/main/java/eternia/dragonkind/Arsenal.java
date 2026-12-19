package eternia.dragonkind;

import java.util.*;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.effect.*;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.*;
import static net.minecraft.world.entity.EquipmentSlotGroup.*;
import static io.github.manasmods.manascore.attribute.api.ManasCoreAttributes.CRITICAL_ATTACK_CHANCE;
import static io.github.manasmods.tensura.registry.attribute.TensuraAttributes.DODGE_NEGATE_CHANCE;

final class Arsenal {
    static ResourceLocation key(String path){return ResourceLocation.fromNamespaceAndPath(Dragonkind.ID,path);}
    enum Form {
        SHORTSWORD(63,1.95f,12,25,"Duel • +18% damage while the offhand is empty"),
        LONGSWORD(89,1.55f,15,28,"Longsword • extended reach (+0.6 blocks)"),
        DAGGER(44,2.6f,26,8,"Ambush • +65% damage from behind, shorter reach"),
        AXE(131,.88f,8,18,"Split • +1% damage per target armor point, up to 30%"),
        SPEAR(78,1.42f,10,32,"Reach • +30% beyond 3 blocks, −25% inside 2"),
        SCYTHE(83,1.18f,9,14,"Reap • wide sweeps, +35% below 35% target health"),
        PICKAXE(42,1.25f,5,10,"Excavate • extra block reach and faster mining"),
        SICKLE(53,2.1f,17,20,"Hook • +35% against a moving target • tills soil");
        final int damage,crit,precision;
        final float speed;
        final String hint;
        Form(int d,float s,int c,int p,String h){damage=d;speed=s;crit=c;precision=p;hint=h;}
        String id(){return name().toLowerCase(Locale.ROOT);}
    }
    record Gear(String species,Form form){}
    private static final Map<Item,Gear> weapons=new IdentityHashMap<>();
    static void register(String species){
        for(Form f:Form.values()){
            Engine.materials.add(Engine.ITEMS.register(species+"_"+f.id(),()->weapon(new Gear(species,f))));
        }
        for(boolean heavy:new boolean[]{false,true}){
            String id=species+(heavy?"_heavy":"_light");
            var material=Engine.ARMOR.register(id,()->new ArmorMaterial(Map.of(
                ArmorItem.Type.HELMET,heavy?18:9, ArmorItem.Type.CHESTPLATE,heavy?29:15,
                ArmorItem.Type.LEGGINGS,heavy?23:12, ArmorItem.Type.BOOTS,heavy?14:8,
                ArmorItem.Type.BODY,heavy?29:15),heavy?21:29,net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_NETHERITE,
                ()->Ingredient.of(BuiltInRegistries.ITEM.get(key(species+"_scale"))),
                List.of(new ArmorMaterial.Layer(key(id))),heavy?11:5,heavy?.22f:.06f));
            for(var slot:List.of(ArmorItem.Type.HELMET,ArmorItem.Type.CHESTPLATE,ArmorItem.Type.LEGGINGS,ArmorItem.Type.BOOTS)){
                Engine.materials.add(Engine.ITEMS.register(id+"_"+slot.name().toLowerCase(Locale.ROOT),
                    ()->new Plate(material,slot,heavy,id)));
            }
        }
        for(boolean eye:new boolean[]{true,false})
            Engine.materials.add(Engine.ITEMS.register(species+(eye?"_lens":"_brooch"),()->new Charm(species,eye)));
    }
    static ItemAttributeModifiers add(ItemAttributeModifiers m,Holder<Attribute> a,String name,double amount,EquipmentSlotGroup group){
        return m.withModifierAdded(a,new AttributeModifier(key(name),amount,ADD_VALUE),group);
    }
    static ItemAttributeModifiers speed(ItemAttributeModifiers m,String name,double amount,EquipmentSlotGroup group){
        return m.withModifierAdded(Attributes.MOVEMENT_SPEED,new AttributeModifier(key(name),amount,ADD_MULTIPLIED_BASE),group);
    }
    static final class Plate extends DragonArmor {
        final boolean heavy;
        Plate(Holder<ArmorMaterial> material,Type slot,boolean heavy,String id){
            super(material,slot,new Properties().durability(heavy?3600:1800).fireResistant().rarity(Rarity.EPIC),id);
            this.heavy=heavy;
        }
        @Override public ItemAttributeModifiers getDefaultAttributeModifiers(){
            var group=EquipmentSlotGroup.bySlot(type.getSlot());
            String id="weight_"+type.getName();
            var m=speed(super.getDefaultAttributeModifiers(),id,heavy?-.045:.04,group);
            return switch(type){
                case HELMET -> add(m,heavy?Attributes.ARMOR_TOUGHNESS:DODGE_NEGATE_CHANCE,id+"_focus",heavy?2:12,group);
                case CHESTPLATE -> add(m,heavy?Attributes.MAX_HEALTH:Attributes.ATTACK_SPEED,id+"_core",heavy?60:.15,group);
                case LEGGINGS -> add(m,heavy?Attributes.ATTACK_DAMAGE:Attributes.SNEAKING_SPEED,id+"_stance",heavy?8:.25,group);
                case BOOTS -> add(m,heavy?Attributes.STEP_HEIGHT:Attributes.SAFE_FALL_DISTANCE,id+"_stride",heavy?.5:5,group);
                default -> m;
            };
        }
        @Override public void appendHoverText(ItemStack s,TooltipContext c,List<Component> lines,TooltipFlag flag){
            lines.add(Component.literal(heavy?"3,600 durability • −4.5% base speed":"1,800 durability • +4% base speed").withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    }
    static final class Charm extends Item {
        final boolean lens;
        final String affinity;
        Charm(String id,boolean eye){
            super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC).attributes(charmStats(id,eye)));lens=eye;affinity=id;
        }
        @Override public void appendHoverText(ItemStack stack,TooltipContext c,List<Component> lines,TooltipFlag flag){
            if(lens)lines.add(Component.literal("Matching tools and blades • pulses recharge 1s faster").withStyle(net.minecraft.ChatFormatting.AQUA));
            else Resonance.describe(affinity,lines);
            lines.add(Component.literal(lens?"Offhand • reveal nearby visible monsters every 3s":"Offhand • below 30% HP, cleanse and heal 10% • 60s").withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        @Override public void inventoryTick(ItemStack stack,net.minecraft.world.level.Level world,Entity entity,int slot,boolean selected){
            if(!(world instanceof ServerLevel w)||!(entity instanceof Player p)||p.getOffhandItem()!=stack||!p.isAlive()||p.isSpectator())return;
            if(lens&&p.tickCount%60==0){
                int count=0;
                for(var mob:w.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class,p.getBoundingBox().inflate(24))){
                    if(!p.isAlliedTo(mob)&&p.distanceToSqr(mob)<=576&&p.hasLineOfSight(mob)){
                        mob.addEffect(new MobEffectInstance(MobEffects.GLOWING,65,0,false,false),p);
                        if(++count==12)break;
                    }
                }
            }else if(!lens&&p.getHealth()<p.getMaxHealth()*.3f&&Armory.ready(p,"DKBroochUntil",1200)){
                Armory.cleanse(p);p.heal(p.getMaxHealth()*.1f);Resonance.defend(p,affinity);
            }
        }
    }
    static ItemAttributeModifiers charmStats(String id,boolean eye){
        var m=ItemAttributeModifiers.EMPTY;
        if(eye){
            m=add(m,Attributes.ARMOR,"lens_cost",-6,OFFHAND);
            return switch(id){
                case "light" -> add(m,Attributes.ATTACK_SPEED,"solar",.35,OFFHAND);
                case "earth" -> add(m,Attributes.BLOCK_INTERACTION_RANGE,"quarry",1.5,OFFHAND);
                case "inferno" -> add(m,CRITICAL_ATTACK_CHANCE,"ember",16,OFFHAND);
                case "glacial" -> add(m,Attributes.ENTITY_INTERACTION_RANGE,"rime",.75,OFFHAND);
                case "tempest" -> add(m,DODGE_NEGATE_CHANCE,"gale",28,OFFHAND);
                default -> add(m,Attributes.ATTACK_DAMAGE,"hollow",14,OFFHAND);
            };
        }
        m=add(m,Attributes.ATTACK_SPEED,"brooch_cost",-.18,OFFHAND);
        return switch(id){
            case "light" -> add(m,Attributes.MAX_HEALTH,"dawn",100,OFFHAND);
            case "earth" -> add(m,Attributes.ARMOR,"stone",10,OFFHAND);
            case "inferno" -> add(m,Attributes.ARMOR_TOUGHNESS,"basalt",8,OFFHAND);
            case "glacial" -> add(m,Attributes.KNOCKBACK_RESISTANCE,"ice",.35,OFFHAND);
            case "tempest" -> speed(m,"wind",.14,OFFHAND);
            default -> add(m,Attributes.MAX_HEALTH,"bone",80,OFFHAND);
        };
    }
    static Item weapon(Gear gear){
        Form f=gear.form();
        var m=DiggerItem.createAttributes(Tiers.NETHERITE,f.damage,f.speed-4);
        m=add(m,CRITICAL_ATTACK_CHANCE,"edge",f.crit,MAINHAND);
        m=add(m,DODGE_NEGATE_CHANCE,"aim",f.precision,MAINHAND);
        switch(f){
            case LONGSWORD -> m=add(m,Attributes.ENTITY_INTERACTION_RANGE,"long",.6,MAINHAND);
            case DAGGER -> m=add(m,Attributes.ENTITY_INTERACTION_RANGE,"short",-.55,MAINHAND);
            case SPEAR -> m=add(m,Attributes.ENTITY_INTERACTION_RANGE,"thrust",1.6,MAINHAND);
            case SCYTHE -> m=add(m,Attributes.SWEEPING_DAMAGE_RATIO,"arc",.65,MAINHAND);
            case PICKAXE -> {
                m=add(m,Attributes.BLOCK_INTERACTION_RANGE,"dig",1.5,MAINHAND);
                m=add(m,Attributes.MINING_EFFICIENCY,"excavate",18,MAINHAND);
            }
            case SICKLE -> m=add(m,Attributes.MINING_EFFICIENCY,"harvest",10,MAINHAND);
            default -> {}
        }
        var props=new Item.Properties().attributes(m).fireResistant().rarity(Rarity.EPIC);
        Item item=switch(f){
            case AXE -> new AxeItem(Tiers.NETHERITE,props){
                @Override public void appendHoverText(ItemStack s,TooltipContext c,List<Component> l,TooltipFlag t){describe(gear,l);}
            };
            case PICKAXE -> new PickaxeItem(Tiers.NETHERITE,props){
                @Override public void appendHoverText(ItemStack s,TooltipContext c,List<Component> l,TooltipFlag t){describe(gear,l);}
            };
            case SICKLE -> new HoeItem(Tiers.NETHERITE,props){
                @Override public void appendHoverText(ItemStack s,TooltipContext c,List<Component> l,TooltipFlag t){describe(gear,l);}
            };
            default -> new SwordItem(Tiers.NETHERITE,props){
                @Override public void appendHoverText(ItemStack s,TooltipContext c,List<Component> l,TooltipFlag t){describe(gear,l);}
            };
        };
        weapons.put(item,gear);
        return item;
    }
    static void describe(Gear g,List<Component> l){
        l.add(Component.literal("30% elemental damage against dragons").withStyle(net.minecraft.ChatFormatting.AQUA));
        l.add(Component.literal(g.form().hint).withStyle(net.minecraft.ChatFormatting.GRAY));
        l.add(Component.literal(switch(g.species()){
            case "light" -> "Dawn • cleanse and reveal the enemy";
            case "earth" -> "Quake • ground and slow the enemy";
            case "inferno" -> "Eruption • ignite and launch the victim";
            case "glacial" -> "Rime • freeze and slow, gain Absorption IV for 5s";
            case "tempest" -> "Slipstream • gain Speed III and Jump II for 4s";
            default -> "Hollow • expose the target and inflict Weakness IV for 6s";
        }).withStyle(net.minecraft.ChatFormatting.GRAY));
        l.add(Component.literal("On damaging hit • shared 8s • matching suit 5s").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
    static Gear held(LivingEntity victim,net.minecraft.world.damagesource.DamageSource src){
        if(!(victim.level() instanceof ServerLevel)||!src.is(DamageTypes.PLAYER_ATTACK)
            ||!(src.getDirectEntity() instanceof Player p)||p!=src.getEntity()||p==victim||p.isAlliedTo(victim)||victim instanceof net.minecraft.world.entity.decoration.ArmorStand
            ||(victim instanceof TamableAnimal pet&&pet.isOwnedBy(p))
            ||(victim instanceof Player other&&!p.canHarmPlayer(other)))return null;
        return weapons.get(p.getMainHandItem().getItem());
    }
    static void strike(LivingDamageEvent.Pre e){
        LivingEntity v=e.getEntity();
        Gear g=held(v,e.getSource());
        if(g==null||e.getNewDamage()<=0)return;
        Player p=(Player)e.getSource().getEntity();
        double factor=Edge.factor(g.form().id(),p.getOffhandItem().isEmpty(),v.getArmorValue(),
            p.distanceToSqr(v),v.getHealth()/v.getMaxHealth(),v.getDeltaMovement().horizontalDistanceSqr(),
            g.form()==Form.DAGGER?v.getLookAngle().multiply(1,0,1).normalize().dot(
                p.position().subtract(v.position()).multiply(1,0,1).normalize()):0);
        // Only the elemental portion follows the Tao chart. Steel still connects.
        float element=Resonance.contact(g.species(),v);
        e.setNewDamage((float)(e.getNewDamage()*factor*Pulse.damage(element)));
    }
    static void awaken(LivingDamageEvent.Post e){
        LivingEntity v=e.getEntity();
        Gear g=held(v,e.getSource());
        if(g==null||e.getNewDamage()<=0)return;
        Player p=(Player)e.getSource().getEntity();
        ServerLevel level=(ServerLevel)v.level();
        long now=level.getGameTime(),remaining=p.getPersistentData().getLong("DragonkindPulseUntil")-now;
        if(remaining>0&&remaining<=160)return;
        if(Resonance.contact(g.species(),v)==0)return;
        boolean lens=p.getOffhandItem().getItem() instanceof Charm c&&c.lens&&c.affinity.equals(g.species());
        p.getPersistentData().putLong("DragonkindPulseUntil",now+Pulse.delay(g.species().equals(DragonSword.suit(p)),lens));
        switch(g.species()){
            case "light" -> {Armory.cleanse(p);v.addEffect(new MobEffectInstance(MobEffects.GLOWING,140,0),p);}
            case "earth" -> {v.push(0,-.75,0);v.hurtMarked=true;v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,80,3),p);}
            case "inferno" -> {
                v.setRemainingFireTicks(Math.max(v.getRemainingFireTicks(),100));
                v.knockback(1.7,p.getX()-v.getX(),p.getZ()-v.getZ());v.hurtMarked=true;
            }
            case "glacial" -> {
                v.setTicksFrozen(Math.max(v.getTicksFrozen(),200));
                v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,60,2),p);
                p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,100,3));
            }
            case "tempest" -> {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED,80,2));
                p.addEffect(new MobEffectInstance(MobEffects.JUMP,80,1));
            }
            default -> {
                v.addEffect(new MobEffectInstance(MobEffects.GLOWING,120,0),p);
                v.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,120,3),p);
            }
        }
        level.sendParticles(switch(g.species()){
            case "light" -> ParticleTypes.END_ROD;case "earth" -> ParticleTypes.CRIT;case "inferno" -> ParticleTypes.FLAME;
            case "glacial" -> ParticleTypes.SNOWFLAKE;
            case "tempest" -> ParticleTypes.CLOUD;
            default -> ParticleTypes.DRAGON_BREATH;
        },v.getX(),v.getY()+v.getBbHeight()*.5,v.getZ(),18,.45,.45,.45,.06);
    }
}
