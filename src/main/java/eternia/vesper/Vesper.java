package eternia.vesper;

import eternia.text.Voice;
import eternia.artisans.PlayerPoints;
import eternia.economy.Money;
import eternia.creation.Creation;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.commands.CommandSourceStack;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.*;
import static net.minecraft.commands.Commands.*;

public final class Vesper {
    private Vesper() {}
    public static final String SHOP = "Gribble's Grabables";
    private static final String MERCHANT_NAME = "Gribble | " + SHOP;
    private static final String[] GREETINGS = {
        "Welcome to Gribble's Grabables! Grab a grabable. That's why they're called that.",
        "I remember every recipe perfectly. Which bottle I put it in? Not a clue!",
        "This one grants the power of a god! Or ears. I forget which.",
        "I invented an immortality potion yesterday. Hang on... was it immortality or instant mortality?",
        "Ten silver coins! I counted them twice. Once yesterday and once tomorrow.",
        "Labels? Brilliant idea! Remind me to invent those."
    };
    private static final String RECORD="vesperFates", FATAL="vesperFinalPending", MERCHANT="eternia_vesper", COIN_PRICE="eternia_gribble_coin_price";
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems("eternia");
    private static final DeferredRegister<CreativeModeTab> TABS=DeferredRegister.create(Registries.CREATIVE_MODE_TAB,"eternia");
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS=DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES,"eternia");
    public static final Supplier<AttachmentType<Integer>> LOOK=ATTACHMENTS.register("vesper_look",
        ()->AttachmentType.builder(()->0).sync(ByteBufCodecs.VAR_INT).build());
    public static final DeferredItem<Draught> DRAUGHT=ITEMS.registerItem("vesper_draught",Draught::new,
        ()->new Item.Properties().stacksTo(1).usingConvertsTo(Items.GLASS_BOTTLE)
            .component(DataComponents.CONSUMABLE,Consumables.defaultDrink().build()));
    public static void register(IEventBus bus) {
        ITEMS.register(bus); ATTACHMENTS.register(bus);
        TABS.register("vesper",()->CreativeModeTab.builder().title(Component.literal(SHOP))
            .icon(()->new ItemStack(DRAUGHT.get())).displayItems((params,out)->out.accept(DRAUGHT.get())).build());
        TABS.register(bus);
        NeoForge.EVENT_BUS.addListener(Vesper::tick);
        NeoForge.EVENT_BUS.addListener(Vesper::merchant);
        NeoForge.EVENT_BUS.addListener(Vesper::greet);
        NeoForge.EVENT_BUS.addListener(Vesper::commands);
    }
    /** All mystery bottles are identical; the server chooses a result only after consumption. */
    public static final class Draught extends Item {
        Draught(Properties p){super(p);}
        @Override public InteractionResult use(Level level,Player player,InteractionHand hand) {
            if (!player.isShiftKeyDown()) {
                if(player instanceof ServerPlayer p) p.sendSystemMessage(Component.literal(
                    "FINAL WARNING: this can erase your character, all progression and possessions. Crouch and hold use to accept.").withStyle(ChatFormatting.RED),true);
                return InteractionResult.FAIL;
            }
            if(player instanceof ServerPlayer p && (!PlayerPoints.systemus(p)||Creation.pending(p)||p.isCreative()||p.isSpectator()
                    ||PlayerPoints.journal(p).getBooleanOr(FATAL,false))) {
                p.sendSystemMessage(Component.literal("Only a living, created survival character can drink this.").withStyle(ChatFormatting.RED),true);
                return InteractionResult.FAIL;
            }
            return super.use(level,player,hand);
        }
        @Override public ItemStack finishUsingItem(ItemStack stack,Level level,LivingEntity who) {
            if(who instanceof ServerPlayer p) {
                if(!p.isShiftKeyDown()||!PlayerPoints.systemus(p)||Creation.pending(p)||p.isCreative()||p.isSpectator()
                    ||PlayerPoints.journal(p).getBooleanOr(FATAL,false)) return stack;
                var result=super.finishUsingItem(stack,level,who);
                apply(p,Fates.roll(p.getRandom().nextInt(10000),p.getRandom(),owned(p)));
                return result;
            }
            return super.finishUsingItem(stack,level,who);
        }
        @Override public void appendHoverText(ItemStack stack,TooltipContext context,TooltipDisplay display,Consumer<Component> lines,TooltipFlag flag) {
            lines.accept(Component.literal("Gribble forgot what was in this bottle.").withStyle(ChatFormatting.GOLD));
            lines.accept(Component.literal("Unknown permanent fate. Even milk or ordinary death cannot undo it.").withStyle(ChatFormatting.LIGHT_PURPLE));
            lines.accept(Component.literal("May cause irreversible RP death and character reset.").withStyle(ChatFormatting.RED));
            lines.accept(Component.literal("Crouch + hold use to accept the risk.").withStyle(ChatFormatting.GRAY));
        }
    }
    static Set<String> owned(ServerPlayer p) {
        var result=new LinkedHashSet<String>();
        for(String id:PlayerPoints.journal(p).getStringOr(RECORD,"").split(",")) if(Fates.find(id)!=null)result.add(id);
        return result;
    }
    static void apply(ServerPlayer p,Fates.Fate f) {
        if(f.kind()==Fates.Kind.DEATH) {
            // Persist first. Wipe after item use completes, so the consumed bottle cannot reappear in the new inventory.
            PlayerPoints.journal(p).putBoolean(FATAL,true); PlayerPoints.save(p);
            Voice.DANGER.say("Your incarnation has ended", "You drank it to the last drop.").from("The Final Draught").to(p);
            return;
        }
        var current=owned(p);
        boolean fresh=current.add(f.id());
        PlayerPoints.journal(p).putString(RECORD,String.join(",",current));PlayerPoints.save(p);
        enforce(p,current);
        Voice.SOUL.say(f.name(), f.description()+(eternia.race.Coat.keeps(p,f.look())!=f.look()?" {-Your body keeps its own ears and tail}, the rest works.":"")+(fresh?" **It is yours for life.**":" It was already part of your soul.")).from("Gribble's bottle").to(p);
    }
    static Identifier modifier(Fates.Fate f,int index) {return Identifier.fromNamespaceAndPath("eternia","vesper_"+f.id()+"_"+index);}
    static void enforce(ServerPlayer p,Set<String> current) {
        int look=0;
        for(var f:Fates.ALL) {
            boolean active=current.contains(f.id());
            if(active) look|=f.look();
            for(int i=0;i<f.stats().size();i++){
                var stat=f.stats().get(i);var attr=p.getAttribute(stat.attribute());if(attr==null)continue;
                var id=modifier(f,i);
                if(active && !attr.hasModifier(id))attr.addOrUpdateTransientModifier(new AttributeModifier(id,stat.value(),
                    stat.multiplier()?AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL:AttributeModifier.Operation.ADD_VALUE));
                else if(!active&&attr.hasModifier(id))attr.removeModifier(id);
            }
            if(active) for(var effect:f.effects()) {
                var existing=p.getEffect(effect.effect());
                if(existing==null||existing.getAmplifier()<effect.amplifier()||
                    (existing.getAmplifier()==effect.amplifier()&&existing.getDuration()<300))
                    p.addEffect(new MobEffectInstance(effect.effect(),400,effect.amplifier(),false,false,true));
            }
        }
        look=eternia.race.Coat.keeps(p,look);   // nobody grows the ears or tail of a second animal
        if(p.getData(LOOK)!=look)p.setData(LOOK,look);
        if(p.getHealth()>p.getMaxHealth())p.setHealth(p.getMaxHealth());
    }
    static void tick(PlayerTickEvent.Post e) {
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        if(settleFatal(p))return;
        if(p.tickCount%20==0)enforce(p,owned(p));
    }
    static boolean settleFatal(ServerPlayer p) {
        if(!PlayerPoints.journal(p).getBooleanOr(FATAL,false))return false;
        if(!p.isAlive())return false;
        enforce(p,Set.of()); if(!eternia.family.Heirs.pass(p))PlayerPoints.reincarnate(p);return true;
    }
    private static void merchant(EntityJoinLevelEvent e) {
        // An uncommon replacement for a natural wandering trader. Already saved encounters never reroll their stock.
        if(!(e.getLevel() instanceof ServerLevel l)||!(e.getEntity() instanceof AbstractVillager trader)
            ||trader.getType()!=EntityTypes.WANDERING_TRADER||trader.entityTags().contains("eternia_coin_market"))return;
        // Preserve inventory and exhausted trades when an existing merchant from the previous build loads.
        if(trader.entityTags().contains(MERCHANT)){
            nameMerchant(trader);
            if(!trader.entityTags().contains(COIN_PRICE)){
                var offers=trader.getOffers();
                int uses=offers.isEmpty()?0:Math.min(3,offers.get(0).getUses());
                price(trader);
                for(int i=0;i<uses;i++)offers.get(0).increaseUses();
            }
            return;
        }
        if(!e.loadedFromDisk()&&l.dimension()==Level.OVERWORLD&&l.getRandom().nextInt(5)==0) outfit(trader);
    }
    public static void capitalShop(AbstractVillager trader) {outfit(trader);}
    static void outfit(AbstractVillager trader) {
        trader.addTag(MERCHANT);
        nameMerchant(trader);
        price(trader);
    }
    private static void price(AbstractVillager trader) {
        var offers=trader.getOffers();offers.clear();
        offers.add(new MerchantOffer(new ItemCost(Money.item(Money.Coin.SILVER),10),new ItemStack(DRAUGHT.get()),3,0,0f));
        trader.addTag(COIN_PRICE);
    }
    private static void nameMerchant(AbstractVillager trader) {
        trader.setCustomName(Component.literal(MERCHANT_NAME).withStyle(ChatFormatting.GOLD));
        trader.setCustomNameVisible(true);
    }
    private static void greet(PlayerInteractEvent.EntityInteract e) {
        if (!(e.getEntity() instanceof ServerPlayer p)||e.getHand()!=InteractionHand.MAIN_HAND
            ||!(e.getTarget() instanceof AbstractVillager trader)||!trader.entityTags().contains(MERCHANT)||!trader.isAlive())return;
        Voice.FOLK.say("", GREETINGS[p.getRandom().nextInt(GREETINGS.length)]).from("Gribble").to(p);
    }
    private static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(command("gribble"));
        // Older playtest commands remain available; no saved potion or fate identifiers are renamed.
        e.getDispatcher().register(command("vesper"));
    }
    private static LiteralArgumentBuilder<CommandSourceStack> command(String root) {
        return literal(root)
            .then(literal("fate").executes(c->{
                var p=c.getSource().getPlayerOrException();var ids=owned(p);
                Voice.SOUL.say(ids.isEmpty()?"No fate from a bottle yet":"What the bottles made of you", ids.isEmpty()?"Gribble would be happy to change that.":"These stay for your whole life:").from("Gribble's Grabables").to(p);
                for(String id:ids){var f=Fates.find(id);Voice.SOUL.say(f.name(), f.description()).from("Gribble's Grabables").to(p);}
                return 1;
            }))
            .then(literal("summon").requires(s->s.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER))
                .executes(c->{
                    var p=c.getSource().getPlayerOrException();var l=(ServerLevel)p.level();
                    var trader=EntityTypes.WANDERING_TRADER.create(l,EntitySpawnReason.COMMAND);if(trader==null)return 0;
                    outfit(trader);trader.snapTo(p.getX(),p.getY(),p.getZ()+2,p.getYRot(),0);
                    trader.setDespawnDelay(48000);l.addFreshEntity(trader);return 1;
                }))
            .then(literal("test").requires(s->s.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER))
                .then(argument("outcome",com.mojang.brigadier.arguments.StringArgumentType.word())
                    .suggests((c,b)->{for(var f:Fates.ALL)if(f.id().startsWith(b.getRemainingLowerCase()))b.suggest(f.id());return b.buildFuture();})
                    .then(literal("confirm").executes(c->{
                        var p=c.getSource().getPlayerOrException();var f=Fates.find(com.mojang.brigadier.arguments.StringArgumentType.getString(c,"outcome"));
                        if(f==null||!PlayerPoints.systemus(p)||Creation.pending(p))return 0;
                        apply(p,f);return 1;
                    }))));

    }
    /** Isolated mock character: no live player is wiped by a launch test. */
    public static String smoke(ServerLevel l) {
        var report=Fates.smoke();
        var trader=EntityTypes.WANDERING_TRADER.create(l,EntitySpawnReason.COMMAND);
        if(trader==null)throw new IllegalStateException("Gribble could not be created");
        outfit(trader);
        if(!MERCHANT_NAME.equals(trader.getCustomName().getString())||trader.getOffers().size()!=1||!trader.getOffers().get(0).getBaseCostA().is(Money.item(Money.Coin.SILVER)))
            throw new IllegalStateException("Gribble shop name or stock is missing");
        var original=trader.getOffers().get(0);
        nameMerchant(trader);
        if(trader.getOffers().get(0)!=original)throw new IllegalStateException("Gribble rename replaced stock");
        if(!l.getServer().isDedicatedServer())return report;
        var at=l.getRespawnData().pos();
        ServerPlayer p=eternia.dev.Mock.join(l,"vesper",at.getX()+.5,at.getY()+2,at.getZ()+.5);
        try {
            if(!PlayerPoints.systemus(p))throw new IllegalStateException("Gribble test needs active Systemus");
            PlayerPoints.body(p);
            apply(p,Fates.find("rabbit"));apply(p,Fates.find("owl_sight"));apply(p,Fates.find("iron_heart"));
            var hp=p.getMaxHealth();apply(p,Fates.find("iron_heart"));
            if(hp!=p.getMaxHealth()||owned(p).size()!=3||p.getData(LOOK)!=3)
                throw new IllegalStateException("Gribble duplicate/appearance");
            p.removeAllEffects();enforce(p,owned(p));
            if(!p.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION))throw new IllegalStateException("Gribble milk bypass");
            p=eternia.dev.Mock.again(p);enforce(p,owned(p));
            if(owned(p).size()!=3||p.getData(LOOK)!=3)throw new IllegalStateException("Gribble journal lost on relog");
            p.getInventory().setItem(0,new ItemStack(Items.DIAMOND,32));
            p.getEnderChestInventory().setItem(0,new ItemStack(Items.EMERALD,32));
            com.eternia.glory.GloryLedger.get(l.getServer()).set(p.getUUID(),5);
            com.eternia.glory.GloryLedger.get(l.getServer()).setOrdinary(p.getUUID(),1000);
            PlayerPoints.learn(p,"dash");PlayerPoints.grant(p,50);
            apply(p,Fates.find("final_death"));
            if(!PlayerPoints.savedJournal(p).getBooleanOr(FATAL,false))throw new IllegalStateException("Gribble fatal roll not saved");
            if(!settleFatal(p)||!Creation.pending(p)||!eternia.creation.WhiteRoom.in(p)
                    ||!p.getInventory().isEmpty()||!p.getEnderChestInventory().isEmpty()
                    ||com.eternia.glory.shop.Purse.bank(p)!=0||Money.bank(p)!=0||!PlayerPoints.skills(p).isEmpty()
                    ||!owned(p).isEmpty()||p.getData(LOOK)!=0||settleFatal(p))
                throw new IllegalStateException("Gribble reincarnation wipe failed");
            return report+"; persistence, duplicates, milk, and RP reset passed";
        } finally {eternia.dev.Mock.leave(p);}
    }
}
