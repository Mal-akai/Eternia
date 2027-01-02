package eternia.mythical;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import eternia.artisans.PlayerPoints;
import eternia.power.Element;
import eternia.power.Hit;
import eternia.vfx.SpellFx;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import eternia.power.Vfx;

/** Mythical beasts: registration, their items and the operator commands. Rules shared by all of them: {@link MythicalBeast}. */
public final class Mythical {
    private Mythical() {}
    /** How long a defeated beast rests before it can come again: seven Minecraft days. */
    static final long REST = 7 * 24000L;
    private static final int TRUST_FUND_WAIT = 12000;
    /** What the Main Breaker does on its way. It grows with the soul, and players take less, like from a skill. */
    private static final float SURGE = 25;

    private static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities("eternia");
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("eternia");
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(net.minecraft.core.registries.Registries.CREATIVE_MODE_TAB, "eternia");

    public static final DeferredHolder<EntityType<?>, EntityType<Aurelith>> AURELITH = ENTITIES.registerEntityType("aurelith", Aurelith::new, MobCategory.MONSTER,
        b -> b.sized(5f, 5.2f).eyeHeight(5f).fireImmune().clientTrackingRange(16).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<Ohmen>> OHMEN = ENTITIES.registerEntityType("ohmen", Ohmen::new, MobCategory.MONSTER,
        b -> b.sized(4.4f, 6.2f).eyeHeight(4.4f).fireImmune().clientTrackingRange(16).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<Cindervow>> CINDERVOW = ENTITIES.registerEntityType("cindervow", Cindervow::new, MobCategory.MONSTER,
        b -> b.sized(3.3f, 5.6f).eyeHeight(5.2f).fireImmune().clientTrackingRange(16).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<Nacreveil>> NACREVEIL = ENTITIES.registerEntityType("nacreveil", Nacreveil::new, MobCategory.MONSTER,
        b -> b.sized(5.2f, 5.5f).eyeHeight(4.0f).fireImmune().clientTrackingRange(16).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<Encore>> ENCORE = ENTITIES.registerEntityType("encore", Encore::new, MobCategory.MONSTER,
        b -> b.sized(3.4f, 5.4f).eyeHeight(5f).fireImmune().clientTrackingRange(16).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<Moltilda>> MOLTILDA = ENTITIES.registerEntityType("moltilda", Moltilda::new, MobCategory.MONSTER,
        b -> b.sized(4.4f, 2.9f).eyeHeight(2.6f).fireImmune().clientTrackingRange(16).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<Pindrop>> PINDROP = ENTITIES.registerEntityType("pindrop", Pindrop::new, MobCategory.MONSTER,
        b -> b.sized(4.4f, 6.2f).eyeHeight(5.2f).fireImmune().clientTrackingRange(16).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<RibCage>> RIB_CAGE = ENTITIES.registerEntityType("rib_cage", RibCage::new, MobCategory.MISC,
        b -> b.sized(.5f, 3f).fireImmune().noSave().clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<Deposit>> DEPOSIT = ENTITIES.registerEntityType("gold_deposit", Deposit::new, MobCategory.MISC,
        b -> b.sized(1.4f, 2.2f).fireImmune().noSave().clientTrackingRange(8));

    /** Called Aurelith while there was a ritual. Nothing makes it any more; old ones give back what they cost. */
    static final DeferredItem<Item> DOWN_PAYMENT = ITEMS.registerItem("down_payment", p -> new Note(p, "Aurelith no longer takes appointments.", "Use: get your gold, amethyst and nether star back.") {
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            p.getItemInHand(hand).shrink(1);
            for (var back : List.of(new ItemStack(Blocks.GOLD_BLOCK, 4), new ItemStack(Blocks.AMETHYST_BLOCK, 4), new ItemStack(Items.NETHER_STAR))) p.getInventory().placeItemBackInInventory(back, net.minecraft.util.Prediction.SERVER_ONLY);
            return InteractionResult.SUCCESS;
        }
    }, () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    static final DeferredItem<Item> SPARE_CHANGE = ITEMS.registerItem("spare_change", p -> new Note(p, "It fell off the back of a dragon.", "Use: restores a quarter of your Tao.") {
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) { return spend(player, hand, .25, true); }
    }, () -> new Item.Properties().rarity(Rarity.RARE).fireResistant());
    static final DeferredItem<Item> TRUST_FUND = ITEMS.registerItem("trust_fund", p -> new Note(p, "Aurelith's heart. It has not noticed that it is no longer attached.", "Use: refills all of your Tao.", "Once every ten minutes. It is never used up.") {
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) { return spend(player, hand, 1, false); }
    }, () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());

    static final DeferredItem<Item> LOOSE_WIRE = ITEMS.registerItem("loose_wire", p -> new Note(p, "Do not lick it. Somebody always licks it.", "Use: Speed III and Haste II for 30 seconds.") {
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
            if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            p.addEffect(new MobEffectInstance(MobEffects.SPEED, 600, 2)); p.addEffect(new MobEffectInstance(MobEffects.HASTE, 600, 1));
            p.getCooldowns().addCooldown(stack, 20); stack.consume(1, p);
            p.level().playSound(null, p.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, .6f, 1.8f);
            return InteractionResult.SUCCESS;
        }
    }, () -> new Item.Properties().rarity(Rarity.RARE).fireResistant());
    static final DeferredItem<Item> MAIN_BREAKER = ITEMS.registerItem("main_breaker", p -> new Note(p, "Ohmen's heart. It still kicks.", "Use: become lightning and cross up to 24 blocks,", "striking everything on the way. Every 30 seconds.") {
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (player.getCooldowns().isOnCooldown(player.getItemInHand(hand))) return InteractionResult.FAIL;
            if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            if (!flash(p)) { p.sendSystemMessage(Component.literal("There is no room to go that way."), true); return InteractionResult.FAIL; }
            p.getCooldowns().addCooldown(p.getItemInHand(hand), 600);
            return InteractionResult.SUCCESS;
        }
    }, () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());

    static final DeferredItem<Item> EMBER_ROOT = ITEMS.registerItem("ember_root", p -> new Note(p, "The forest will not forget.", "Use: Resistance II for 20 seconds.") {
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            var stack = player.getItemInHand(hand);
            if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
            if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 400, 1));
            p.getCooldowns().addCooldown(stack, 20); stack.consume(1, p); return InteractionResult.SUCCESS;
        }
    }, () -> new Item.Properties().rarity(Rarity.RARE).fireResistant());

    static final DeferredItem<Item> CINDERHEART = ITEMS.registerItem("cinderheart", p -> new Note(p, "An ember of the forest's memory.", "Use: heal half your maximum health and clear Slowness.", "Once per minute. Never used up.") {
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            var stack = player.getItemInHand(hand);
            if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
            if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            p.heal(p.getMaxHealth() * .5f);
            p.removeEffect(MobEffects.SLOWNESS);
            p.getCooldowns().addCooldown(stack, 1200); return InteractionResult.SUCCESS;
        }
    }, () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());

    static final DeferredItem<Item> PRISM_SHARD = ITEMS.registerItem("prism_shard", p -> new Note(p,"A blade of frozen light.","Use: Night Vision and Invisibility for 15 seconds.") {
        @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
            var stack=player.getItemInHand(hand);
            if(player.getCooldowns().isOnCooldown(stack))return InteractionResult.FAIL;
            if(!(player instanceof ServerPlayer p))return InteractionResult.SUCCESS;
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,300,0));p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY,300,0));
            p.getCooldowns().addCooldown(stack,20);stack.consume(1,p);return InteractionResult.SUCCESS;
        }
    },()->new Item.Properties().rarity(Rarity.RARE).fireResistant());
    static final DeferredItem<Item> PRISMHEART = ITEMS.registerItem("prismheart",p->new Note(p,"Nacreveil's heart. Its light still bends.","Use: Resistance II and Absorption II for 10 seconds.","Once per minute. Never used up.") {
        @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
            var stack=player.getItemInHand(hand);
            if(player.getCooldowns().isOnCooldown(stack))return InteractionResult.FAIL;
            if(!(player instanceof ServerPlayer p))return InteractionResult.SUCCESS;
            p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE,200,1));p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,200,1));
            p.getCooldowns().addCooldown(stack,1200);return InteractionResult.SUCCESS;
        }
    },()->new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());

    static final DeferredItem<Item> STAGE_PLUME = ITEMS.registerItem("stage_plume", p -> new Note(p, "Still warm. Still dramatic.", "Use: Regeneration II for 10 seconds,", "Fire Resistance and Slow Falling for 45 seconds.") {
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
            if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            p.clearFire(); p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1)); p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 900, 0)); p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 900, 0));
            p.getCooldowns().addCooldown(stack, 20); stack.consume(1, p);
            p.level().playSound(null, p.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, .5f, 1.6f);
            return InteractionResult.SUCCESS;
        }
    }, () -> new Item.Properties().rarity(Rarity.RARE).fireResistant());
    static final DeferredItem<Item> LAST_WORD = ITEMS.registerItem("last_word", p -> new Note(p, "Encore's heart. It insists on one more.", "Use: if you die in the next 10 seconds, you do not.", "You rise in a burst of fire with half your health.", "Once every ten minutes. It is never used up.") {
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (player.getCooldowns().isOnCooldown(player.getItemInHand(hand))) return InteractionResult.FAIL;
            if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            LastWord.ready(p); p.getCooldowns().addCooldown(p.getItemInHand(hand), LastWord.WAIT);
            return InteractionResult.SUCCESS;
        }
    }, () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());

    static final DeferredItem<Item> HOT_TAKE = ITEMS.registerItem("hot_take", p -> new Note(p, "Nobody asked for it.", "Use: Strength II for 20 seconds", "and Fire Resistance for 45 seconds.") {
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
            if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            p.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 400, 1)); p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 900, 0));
            p.getCooldowns().addCooldown(stack, 20); stack.consume(1, p);
            p.level().playSound(null, p.blockPosition(), SoundEvents.LAVA_POP, SoundSource.PLAYERS, 1, .8f);
            return InteractionResult.SUCCESS;
        }
    }, () -> new Item.Properties().rarity(Rarity.RARE).fireResistant());
    static final DeferredItem<Item> FLOOR_PLAN = ITEMS.registerItem("floor_plan", p -> new Note(p, "Moltilda's heart. The plan is lava.", "Use: the floor within 8 blocks is lava for 4 seconds.", "It burns every enemy not standing on something.", "Once a minute. It is never used up.") {
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (player.getCooldowns().isOnCooldown(player.getItemInHand(hand))) return InteractionResult.FAIL;
            if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            FloorPlan.draw(p); p.getCooldowns().addCooldown(p.getItemInHand(hand), FloorPlan.WAIT);
            return InteractionResult.SUCCESS;
        }
    }, () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());

    static final DeferredItem<Item> INSIDE_VOICE = ITEMS.registerItem("inside_voice", p -> new Note(p, "A whistle. It does the opposite.", "Use: monsters do not notice you for 30 seconds,", "unless you hit them. Your steps make no sound.") {
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
            if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            Quiet.whisper(p); p.getCooldowns().addCooldown(stack, 20); stack.consume(1, p);
            return InteractionResult.SUCCESS;
        }
    }, () -> new Item.Properties().rarity(Rarity.RARE).fireResistant());
    static final DeferredItem<Item> QUIET_PLEASE = ITEMS.registerItem("quiet_please", p -> new Note(p, "Pindrop's heart. It is still listening.", "Use: for 8 seconds, any enemy within 10 blocks", "who hurts someone is shrieked at.", "Once a minute. It is never used up.") {
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (player.getCooldowns().isOnCooldown(player.getItemInHand(hand))) return InteractionResult.FAIL;
            if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            Quiet.please(p); p.getCooldowns().addCooldown(p.getItemInHand(hand), Quiet.WAIT);
            return InteractionResult.SUCCESS;
        }
    }, () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());

    /** The Main Breaker: to where you look, as lightning. False when there is no room to arrive. */
    static boolean flash(ServerPlayer p) {
        ServerLevel w = p.level(); Vec3 from = p.position(), look = p.getLookAngle(), eye = p.getEyePosition();
        double reach = w.clip(new ClipContext(eye, eye.add(look.scale(24)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation().distanceTo(eye);
        Vec3 to = null;
        for (double d = reach; d > 2 && to == null; d -= .5) { Vec3 at = from.add(look.scale(d)); if (w.noCollision(p, p.getBoundingBox().move(at.subtract(from)))) to = at; }
        if (to == null) return false;
        Vec3 up = new Vec3(0, 1, 0), end = to;
        for (LivingEntity e : w.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().expandTowards(to.subtract(from)).inflate(2), e -> e != p && MythicalBeast.fair(e) && !e.isAlliedTo(p)
                && !(e instanceof net.minecraft.world.entity.TamableAnimal pet && pet.isOwnedBy(p)) && !(e instanceof Player other && !p.canHarmPlayer(other))))
            if (MythicalBeast.gap(e.getBoundingBox(), from.add(up), end.add(up)) < 1) { var source = w.damageSources().indirectMagic(p, p); Hit.of(source).element(Element.LIGHTNING); e.hurtServer(w, source, eternia.progress.Might.later(p, e, SURGE)); }
        p.stopRiding(); p.teleportTo(to.x, to.y, to.z); p.resetFallDistance();
        SpellFx.spawn(w, from.add(up), SpellFx.ARC, Ohmen.HEAT[1], 1.2f, 12, to.subtract(from), (float) to.distanceTo(from), Vfx.Theme.LIGHTNING);
        w.playSound(null, p.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 1.2f, 1.4f);
        return true;
    }

    private static InteractionResult spend(Player player, InteractionHand hand, double share, boolean usedUp) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
        if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        if (PlayerPoints.restoreTao(p, share) <= 0) { p.sendSystemMessage(Component.literal("Your Tao is already full."), true); return InteractionResult.FAIL; }
        p.getCooldowns().addCooldown(stack, usedUp ? 20 : TRUST_FUND_WAIT);
        if (usedUp) stack.consume(1, p);
        p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5f, usedUp ? 1.4f : .7f);
        return InteractionResult.SUCCESS;
    }

    /** An item with a joke on its first line and plain instructions below. */
    private static class Note extends Item {
        private final String joke; private final List<String> lines;
        Note(Properties p, String joke, String... lines) { super(p); this.joke = joke; this.lines = List.of(lines); }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
            out.accept(Component.literal(joke).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            for (String l : lines) out.accept(Component.literal(l).withStyle(ChatFormatting.BLUE));
        }
    }

    /** Every beast there is, for rules that count any of them. */
    public static List<EntityType<?>> all() { return java.util.Arrays.stream(Arrival.ALL).<EntityType<?>>map(k -> k.type().get()).toList(); }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
        TABS.register("mythical", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.eternia.mythical")).icon(() -> new ItemStack(TRUST_FUND.get()))
            .displayItems((params, out) -> List.of(SPARE_CHANGE, TRUST_FUND, LOOSE_WIRE, MAIN_BREAKER, EMBER_ROOT, CINDERHEART, PRISM_SHARD, PRISMHEART, STAGE_PLUME, LAST_WORD, HOT_TAKE, FLOOR_PLAN, INSIDE_VOICE, QUIET_PLEASE).forEach(i -> out.accept(i.get()))).build());
        TABS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> { e.put(AURELITH.get(), Aurelith.attributes().build()); e.put(OHMEN.get(), Ohmen.attributes().build()); e.put(CINDERVOW.get(), Cindervow.attributes().build()); e.put(NACREVEIL.get(), Nacreveil.attributes().build()); e.put(ENCORE.get(), Encore.attributes().build()); e.put(MOLTILDA.get(), Moltilda.attributes().build()); e.put(PINDROP.get(), Pindrop.attributes().build()); e.put(RIB_CAGE.get(), net.minecraft.world.entity.Mob.createMobAttributes().build()); e.put(DEPOSIT.get(), net.minecraft.world.entity.Mob.createMobAttributes().build()); });
        NeoForge.EVENT_BUS.addListener(Arrival::tick);
        NeoForge.EVENT_BUS.addListener(Mythical::commands);
        LastWord.install(); FloorPlan.install(); Pindrop.install(); Quiet.install();
        if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) MythicalClient.install(bus);
    }

    /** /mythical summon | energy | break | move | wake, for operators. All but summon act on whichever beasts are awake. */
    private static void commands(RegisterCommandsEvent event) {
        var summon = Commands.literal("summon");
        for (Arrival.Kind who : Arrival.ALL) summon.then(Commands.literal(who.beast()).executes(c -> {
            var there = Ledger.of(c.getSource().getLevel()).where(who.beast());
            if (there != null) { c.getSource().sendFailure(Component.literal(who.name() + " is already awake, near " + there.toShortString() + ". Use /mythical wake if it is lost.")); return 0; }
            return Arrival.arrive(who, c.getSource().getLevel(), c.getSource().getPosition()) == null ? 0 : 1;
        }));
        var move = Commands.argument("name", StringArgumentType.word()).suggests((c, out) -> {
            each(c.getSource().getLevel(), a -> { for (Enum<?> m : a.moves()) if (m.name().toLowerCase(Locale.ROOT).startsWith(out.getRemainingLowerCase())) out.suggest(m.name().toLowerCase(Locale.ROOT)); });
            return out.buildFuture();
        }).executes(c -> {
            String name = StringArgumentType.getString(c, "name"); int[] n = {0};
            each(c.getSource().getLevel(), a -> { for (Enum<?> m : a.moves()) if (m.name().equalsIgnoreCase(name)) { a.begin(m.ordinal()); n[0]++; } });
            return n[0];
        });
        Command<CommandSourceStack> open = c -> each(c.getSource().getLevel(), a -> a.breakOpen(c.getSource().getLevel()));
        event.getDispatcher().register(Commands.literal("mythical").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(summon)
            .then(Commands.literal("energy").then(Commands.argument("percent", FloatArgumentType.floatArg(0, 100)).executes(c -> each(c.getSource().getLevel(), a -> a.setEnergy(FloatArgumentType.getFloat(c, "percent"))))))
            .then(Commands.literal("break").executes(open)).then(Commands.literal("bankrupt").executes(open))
            .then(Commands.literal("move").then(move))
            .then(Commands.literal("wake").executes(c -> { for (Arrival.Kind who : Arrival.ALL) Ledger.of(c.getSource().getLevel()).wake(who.beast()); c.getSource().sendSuccess(() -> Component.literal("The mythical beasts can come again."), true); return 1; })));
    }
    /** Every beast that /mythical summon knows. */
    public static java.util.List<String> names() { return java.util.Arrays.stream(Arrival.ALL).map(Arrival.Kind::name).toList(); }
    private static int each(ServerLevel w, Consumer<MythicalBeast> work) {
        var awake = new java.util.ArrayList<MythicalBeast>();
        for (var e : w.getAllEntities()) if (e instanceof MythicalBeast a && a.isAlive()) awake.add(a);
        awake.forEach(work);
        return awake.size();
    }
}
