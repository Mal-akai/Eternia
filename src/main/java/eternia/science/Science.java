package eternia.science;

import eternia.artisans.Ambient;
import eternia.text.Emphasis;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Eternia's technology: Mana as a force of nature, the research tree, and what it lets players build. Rules: docs/SCIENCE.md. */
public final class Science {
    private Science() {}
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("eternia");
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("eternia");
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, "eternia");
    static final DeferredBlock<Block> DESK = BLOCKS.registerBlock("research_desk", Block::new,
        () -> BlockBehaviour.Properties.of().strength(2.5f).sound(SoundType.WOOD).noOcclusion());
    static final DeferredBlock<BarMagnet> MAGNET = BLOCKS.registerBlock("bar_magnet", BarMagnet::new,
        () -> BlockBehaviour.Properties.of().strength(3f, 6f).sound(SoundType.METAL).noOcclusion());
    static final DeferredItem<BlockItem> DESK_ITEM = ITEMS.registerSimpleBlockItem(DESK), MAGNET_ITEM = ITEMS.registerSimpleBlockItem(MAGNET);
    static final DeferredItem<Item> PARTS = ITEMS.registerSimpleItem("machine_parts");
    static final DeferredItem<Item> LENS = ITEMS.registerSimpleItem("scholars_lens", () -> new Item.Properties().stacksTo(1));
    static final DeferredItem<Item> GAUGE = ITEMS.registerSimpleItem("mana_gauge", () -> new Item.Properties().stacksTo(1));

    public static void register(IEventBus bus) {
        TABS.register("science", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.eternia.science"))
            .icon(() -> new ItemStack(GAUGE.get())).displayItems((params, out) -> {
                out.accept(DESK_ITEM.get()); out.accept(PARTS.get()); out.accept(MAGNET_ITEM.get()); out.accept(LENS.get()); out.accept(GAUGE.get());
            }).build());
        BLOCKS.register(bus); ITEMS.register(bus); TABS.register(bus);
        bus.addListener((RegisterPayloadHandlersEvent e) -> {
            var r = e.registrar("1");
            r.playToClient(ScienceSync.TYPE, ScienceSync.CODEC, (m, c) -> eternia.codex.SciencePanel.receive(m));
            r.playToServer(ScienceSync.Ask.TYPE, ScienceSync.Ask.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) Research.ask(p, m); });
        });
        var game = NeoForge.EVENT_BUS;
        game.addListener(Research::tick);
        game.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p && !eternia.dev.Mock.is(p)) Research.sync(p, false); });
        game.addListener((LevelTickEvent.Post e) -> {
            if (e.getLevel() instanceof ServerLevel l && l.getGameTime() % ManaField.STEP == 0) ManaField.of(l).step(l, l.getGameTime());
        });
        game.addListener(Science::use);
        game.addListener(Science::look);
        game.addListener(Science::air);
    }

    private static void tell(ServerPlayer p, String text) { p.sendOverlayMessage(Emphasis.CHAT.of(text)); }
    private static String number(double n) { return n < 10 && n > 0 ? String.format(java.util.Locale.ROOT, "%.1f", n) : Long.toString(Math.round(n)); }

    private static void use(PlayerInteractEvent.RightClickBlock e) {
        if (e.getHand() != InteractionHand.MAIN_HAND) return;
        var l = e.getLevel();
        var at = e.getPos();
        var state = l.getBlockState(at);
        var held = e.getItemStack();
        boolean desk = state.is(DESK.get()) && !e.getEntity().isShiftKeyDown(), tool = held.is(LENS.get()) || held.is(GAUGE.get());
        boolean drink = held.isEmpty() && e.getEntity().isShiftKeyDown() && Metals.capacity(state) > 0;
        if (!desk && !tool && !drink) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (!(e.getEntity() instanceof ServerPlayer p) || p.isSpectator()) return;
        if (desk) { Research.sync(p, true); return; }
        if (held.is(LENS.get())) { tell(p, metal(p.level(), at)); return; }
        if (held.is(GAUGE.get())) { tell(p, Metals.capacity(state) > 0 ? charge(p.level(), at) : land(p)); return; }
        int got = ManaField.of(p.level()).drink(p, at);
        if (got > 0) tell(p, "{+You drew " + got + " Mana} from the iron.");
        else if (ManaField.held(p.level(), at) >= 1) tell(p, "Your **Mana is full**.");
    }

    /** What a lens sees in a block. */
    static String metal(ServerLevel l, BlockPos at) {
        var s = l.getBlockState(at);
        double cap = Metals.capacity(s), good = Metals.conducts(s);
        if (cap > 0) return "**Ferromagnetic.** Holds up to **" + number(cap) + " Mana** and leaks it slowly. " + (ManaField.held(l, at) >= .5 ? "{+It is glowing.}" : "It is dark.");
        if (good > 0) return "**Conductor.** Carries arcana and stores none. **" + Math.round(good * 100) + "%** as good as copper.";
        if (s.getBlock() instanceof BarMagnet) return "**Magnet.** The **white end (−)** pulls Mana in. The **red end (+)** pushes it away.";
        return "This does **nothing** with Mana.";
    }
    static String charge(ServerLevel l, BlockPos at) {
        double cap = Metals.capacity(l.getBlockState(at)), held = ManaField.held(l, at), pull = ManaField.pull(l, at);
        String why = Metals.hot(l, at) ? "{-Too hot to hold any.}" : pull > .05 ? "{+A south pole is filling it.}" : pull < -.05 ? "{-A north pole is emptying it.}" : held > 0 ? "It is leaking." : "It is empty.";
        return "**" + number(held) + " of " + number(cap) + " Mana.** " + why;
    }
    private static String land(ServerPlayer p) {
        String out = "The land here holds **" + Ambient.land(p.level(), p.blockPosition()) + " of " + Ambient.landCap() + " Mana**.";
        var to = ManaField.of(p.level()).strongest(p.blockPosition());
        if (to == null) return out;
        int dx = to.getX() - p.getBlockX(), dz = to.getZ() - p.getBlockZ();
        String way = (Math.abs(dz) * 2 < Math.abs(dx) ? "" : dz > 0 ? "south" : "north") + (Math.abs(dx) * 2 < Math.abs(dz) ? "" : dx > 0 ? "east" : "west");
        return out + " The needle points **" + (dx == 0 && dz == 0 ? to.getY() > p.getBlockY() ? "up" : "down" : way) + "**.";
    }
    private static void air(PlayerInteractEvent.RightClickItem e) {
        if (!e.getItemStack().is(GAUGE.get())) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (e.getEntity() instanceof ServerPlayer p) tell(p, land(p));
    }
    private static void look(PlayerInteractEvent.EntityInteract e) {
        if (!e.getItemStack().is(LENS.get()) || !(e.getTarget() instanceof LivingEntity seen)) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (e.getEntity() instanceof ServerPlayer p)
            tell(p, "**" + seen.getName().getString() + "** • **" + number(seen.getHealth()) + " of " + number(seen.getMaxHealth()) + " health** • " + seen.getArmorValue() + " armour");
    }
}
