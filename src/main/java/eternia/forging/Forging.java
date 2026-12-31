package eternia.forging;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredItem;

/** Native materials and usable weapons, replacing the old third-party metallurgy inputs. */
public final class Forging {
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems("eternia");
    private static final DeferredRegister<CreativeModeTab> TABS=DeferredRegister.create(Registries.CREATIVE_MODE_TAB,"eternia");
    public static final DeferredItem<Item> MAGISTEEL=ITEMS.registerSimpleItem("magisteel_ingot");
    public static final DeferredItem<Item> PURE=ITEMS.registerSimpleItem("pure_magisteel_ingot");
    public static final DeferredItem<Item> ORICHALCUM=ITEMS.registerSimpleItem("orichalcum_ingot");
    public static final DeferredItem<Item> ADAMANTITE=ITEMS.registerSimpleItem("adamantite_ingot");
    public static final DeferredItem<Item> HIIHIIROKANE=ITEMS.registerSimpleItem("hihiirokane_ingot");
    /** What a fallen star leaves behind. With Mythril it makes Star Metal. */
    public static final DeferredItem<Item> STARDUST=ITEMS.registerSimpleItem("stardust");
    public static final DeferredItem<Item> AETHERIUM=ITEMS.registerSimpleItem("aetherium_ingot");
    public static final DeferredItem<Item> HILT=ITEMS.registerSimpleItem("relic_hilt");
    // Legacy registry weapons retain their IDs. Match a standard native-metal sword.
    public static final DeferredItem<Item> ADAMANTITE_BLADE=ITEMS.registerSimpleItem("adamantite_blade",
        ()->new Item.Properties().sword(ToolMaterial.NETHERITE,0f,-2.4f).attributes(legacyStats(24.5,1.6)).fireResistant());
    public static final DeferredItem<Item> HIIHIIROKANE_BLADE=ITEMS.registerSimpleItem("hihiirokane_blade",
        ()->new Item.Properties().sword(ToolMaterial.NETHERITE,0f,-2.4f).attributes(legacyStats(36.5,1.6)).fireResistant()
            .component(net.minecraft.core.component.DataComponents.UNBREAKABLE,net.minecraft.util.Unit.INSTANCE));
    /** Explicit final tooltip numbers, not a guess at a vanilla material's attack-damage contribution. */
    public static net.minecraft.world.item.component.ItemAttributeModifiers legacyStats(double damage,double speed){
        var add=net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;
        var slot=net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND;
        return net.minecraft.world.item.component.ItemAttributeModifiers.builder()
            .add(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE,
                new net.minecraft.world.entity.ai.attributes.AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,damage-1,add),slot)
            .add(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED,
                new net.minecraft.world.entity.ai.attributes.AttributeModifier(Item.BASE_ATTACK_SPEED_ID,speed-4,add),slot).build();
    }
    /** Whether this was forged with any Pure Mythril in it. */
    public static boolean pure(ItemStack stack){
        var plan=stack.isEmpty()?null:Heritage.plan(stack);
        return plan!=null&&(java.util.Arrays.asList(plan.mix()).contains(Smithing.Metal.PURE)||plan.support()==Smithing.Metal.PURE);
    }
    public static void register(IEventBus bus){
        Smithy.register(bus);
        Stations.register(bus);
        Heritage.register(bus);
        Starfall.register(bus);
        Metals.register();
        TABS.register("forging",()->CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.eternia.forging"))
            .icon(()->new ItemStack(HIIHIIROKANE_BLADE.get()))
            .displayItems((params,out)->{
                out.accept(MAGISTEEL.get());out.accept(PURE.get());out.accept(STARDUST.get());out.accept(ORICHALCUM.get());
                out.accept(ADAMANTITE.get());out.accept(HIIHIIROKANE.get());out.accept(AETHERIUM.get());out.accept(HILT.get());
                Stations.ITEMS_BY_ID.values().forEach(i->out.accept(i.get()));
                out.accept(ADAMANTITE_BLADE.get());out.accept(HIIHIIROKANE_BLADE.get());
            }).build());
        ITEMS.register(bus);TABS.register(bus);
        eternia.relics.SacredRelics.register(bus);
    }
    /** Calls a shooting star down near this player now, for the playtest menu. */
    public static boolean star(net.minecraft.server.level.ServerPlayer p){return Starfall.launch(p.level(),p);}
    private Forging(){}
}
