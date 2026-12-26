package eternia.mythical;

import com.mojang.brigadier.arguments.FloatArgumentType;
import eternia.artisans.PlayerPoints;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Mythical beasts: registration, their items and the operator commands. Rules shared by all of them: {@link MythicalBeast}. */
public final class Mythical {
    private Mythical() {}
    /** How long a defeated beast rests before it can be called again: seven Minecraft days. */
    static final long REST = 7 * 24000L;
    private static final int TRUST_FUND_WAIT = 12000;

    private static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities("eternia");
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("eternia");
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(net.minecraft.core.registries.Registries.CREATIVE_MODE_TAB, "eternia");

    public static final DeferredHolder<EntityType<?>, EntityType<Aurelith>> AURELITH = ENTITIES.registerEntityType("aurelith", Aurelith::new, MobCategory.MONSTER,
        b -> b.sized(5f, 5.2f).eyeHeight(5f).fireImmune().clientTrackingRange(16).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<Deposit>> DEPOSIT = ENTITIES.registerEntityType("gold_deposit", Deposit::new, MobCategory.MISC,
        b -> b.sized(1.4f, 2.2f).fireImmune().noSave().clientTrackingRange(8));

    static final DeferredItem<Item> DOWN_PAYMENT = ITEMS.registerItem("down_payment", p -> new Note(p, "Something very large would like to talk about your account.",
        "Use on a lodestone under open sky, with a gold block", "3 blocks out on each side and an amethyst block", "2 out on each diagonal. Bring friends.") {
        @Override public InteractionResult useOn(UseOnContext c) {
            if (!c.getLevel().getBlockState(c.getClickedPos()).is(Blocks.LODESTONE)) return InteractionResult.PASS;
            if (!(c.getLevel() instanceof ServerLevel w) || !(c.getPlayer() instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            Component no = Rite.refusal(w, c.getClickedPos());
            if (no != null) { p.sendSystemMessage(no.copy().withStyle(ChatFormatting.GOLD)); return InteractionResult.FAIL; }
            c.getItemInHand().consume(1, p);
            Rite.begin(w, c.getClickedPos());
            return InteractionResult.SUCCESS;
        }
    }, () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    static final DeferredItem<Item> SPARE_CHANGE = ITEMS.registerItem("spare_change", p -> new Note(p, "It fell off the back of a dragon.", "Use: restores a quarter of your Tao.") {
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) { return spend(player, hand, .25, true); }
    }, () -> new Item.Properties().rarity(Rarity.RARE).fireResistant());
    static final DeferredItem<Item> TRUST_FUND = ITEMS.registerItem("trust_fund", p -> new Note(p, "Aurelith's heart. It has not noticed that it is no longer attached.", "Use: refills all of your Tao.", "Once every ten minutes. It is never used up.") {
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) { return spend(player, hand, 1, false); }
    }, () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());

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

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        ITEMS.register(bus);
        TABS.register("mythical", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.eternia.mythical")).icon(() -> new ItemStack(TRUST_FUND.get()))
            .displayItems((params, out) -> List.of(DOWN_PAYMENT, SPARE_CHANGE, TRUST_FUND).forEach(i -> out.accept(i.get()))).build());
        TABS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> { e.put(AURELITH.get(), Aurelith.attributes().build()); e.put(DEPOSIT.get(), net.minecraft.world.entity.Mob.createMobAttributes().build()); });
        NeoForge.EVENT_BUS.addListener(Rite::tick);
        NeoForge.EVENT_BUS.addListener(Rite::stopping);
        NeoForge.EVENT_BUS.addListener(Mythical::commands);
        if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) MythicalClient.install(bus);
    }

    /** /mythical summon | energy | bankrupt | move | wake, for operators. */
    private static void commands(RegisterCommandsEvent event) {
        var moves = Commands.literal("move");
        for (Aurelith.Move m : Aurelith.Move.values()) moves.then(Commands.literal(m.name().toLowerCase(java.util.Locale.ROOT)).executes(c -> each(c.getSource().getLevel(), a -> a.begin(m))));
        event.getDispatcher().register(Commands.literal("mythical").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("summon").then(Commands.literal("aurelith").executes(c -> {
                var there = Ledger.of(c.getSource().getLevel()).where("aurelith");
                if (there != null) { c.getSource().sendFailure(Component.literal("Aurelith is already awake, near " + there.toShortString() + ". Use /mythical wake if it is lost.")); return 0; }
                return Rite.wake(c.getSource().getLevel(), c.getSource().getPosition(), true) == null ? 0 : 1;
            })))
            .then(Commands.literal("energy").then(Commands.argument("percent", FloatArgumentType.floatArg(0, 100)).executes(c -> each(c.getSource().getLevel(), a -> a.setEnergy(FloatArgumentType.getFloat(c, "percent"))))))
            .then(Commands.literal("bankrupt").executes(c -> each(c.getSource().getLevel(), a -> a.bankrupt(c.getSource().getLevel()))))
            .then(moves)
            .then(Commands.literal("wake").executes(c -> { Ledger.of(c.getSource().getLevel()).wake("aurelith"); c.getSource().sendSuccess(() -> Component.literal("Aurelith can be called again."), true); return 1; })));
    }
    private static int each(ServerLevel w, Consumer<Aurelith> work) {
        int n = 0;
        for (var e : w.getAllEntities()) if (e instanceof Aurelith a && a.isAlive()) { work.accept(a); n++; }
        return n;
    }
}
