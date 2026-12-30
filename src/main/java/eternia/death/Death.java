package eternia.death;

import java.util.ArrayList;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Death and getting your body back. {@link Fallen} keeps the bodies, {@link SoulRun} is the way to them. Rules: docs/DEATH.md. */
public final class Death {
    private Death() {}
    static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, "eternia");
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("eternia");
    /** Keep one at home: ring it, and the newest body is there. */
    static final net.neoforged.neoforge.registries.DeferredItem<Item> BELL = ITEMS.registerItem("boomerang_bell", x -> new Item(x) {
        @Override public InteractionResult use(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
            if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            if (!Fallen.ring(p)) return InteractionResult.FAIL;
            p.getItemInHand(hand).consume(1, p);
            return InteractionResult.SUCCESS;
        }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, net.minecraft.world.item.component.TooltipDisplay d, java.util.function.Consumer<net.minecraft.network.chat.Component> out, net.minecraft.world.item.TooltipFlag f) {
            for (String line : new String[]{"**Right-click:** your body comes back to you {+at once}.", "**Keep it at home.** It is used up.", "{-Can't reach a dead zone.}"}) out.accept(eternia.text.Emphasis.CHAT.of(line));
        }
    }, () -> new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.UNCOMMON));
    static Identifier id(String path) { return Identifier.fromNamespaceAndPath("eternia", path); }

    public static void register(IEventBus bus) {
        var reaper = Reaper.TYPE;
        ENTITIES.register(bus);
        ITEMS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(reaper.get(), LivingEntity.createLivingAttributes().add(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE, 16).build()));
        bus.addListener((RegisterPayloadHandlersEvent e) -> {
            var r = e.registrar("1");
            r.playToClient(DeathNet.Open.TYPE, DeathNet.Open.CODEC, (m, c) -> BodyScreen.receive(m));
            r.playToClient(DeathNet.Hud.TYPE, DeathNet.Hud.CODEC, (m, c) -> DeathClient.hud(m));
            r.playToClient(DeathNet.Here.TYPE, DeathNet.Here.CODEC, (m, c) -> DeathClient.zone = m.zone());
            r.playToServer(DeathNet.Act.TYPE, DeathNet.Act.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) DeathNet.act(p, m); });
        });
        Fallen.register();
        Soulbound.register();
        Zones.register();
        SoulRun.register();
        NeoForge.EVENT_BUS.addListener(Death::commands);
        eternia.playtest.TestMenu.add("Me", "Leave my body far away", "Your items wait 400 blocks from here. Then get them back.", "body admin far", eternia.playtest.TestMenu.CLOSE);
        eternia.playtest.TestMenu.add("Me", "Calm the Reaper", "It forgets how often you died lately.", "body admin calm", eternia.playtest.TestMenu.CLOSE);
        eternia.playtest.TestMenu.add("Me", "Guild dog, come back now", "No waiting for your things.", "body admin dog", eternia.playtest.TestMenu.CLOSE);
        eternia.playtest.TestMenu.add("Me", "Soulbind what I hold", "Nobody can loot it from your body. Again to undo.", "body admin soulbind", eternia.playtest.TestMenu.CLOSE);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e) -> { if (e.getTabKey().equals(net.minecraft.world.item.CreativeModeTabs.TOOLS_AND_UTILITIES)) e.accept(BELL.get()); });
        if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) DeathClient.install(bus);
    }

    private static void commands(RegisterCommandsEvent e) {
        var root = Commands.literal("body").executes(c -> { DeathNet.act(c.getSource().getPlayerOrException(), new DeathNet.Act(DeathNet.ASK, 0)); return 1; });
        var admin = Commands.literal("admin").requires(c -> c.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER));
        admin.then(Commands.literal("far").executes(c -> far(c.getSource().getPlayerOrException()) ? 1 : 0));
        admin.then(Commands.literal("calm").executes(c -> { Fallen.calm(c.getSource().getPlayerOrException()); return 1; }));
        root.then(Commands.literal("standup").executes(c -> { var p = c.getSource().getPlayerOrException(); String no = Fallen.standup(p); if (no != null) Fallen.tell(p, no); return no == null ? 1 : 0; }));
        admin.then(Commands.literal("dog").executes(c -> { Dogs.hurry(c.getSource().getPlayerOrException()); return 1; }));
        admin.then(Commands.literal("soulbind").executes(c -> {
            var p = c.getSource().getPlayerOrException(); var s = p.getMainHandItem();
            if (s.isEmpty()) { Fallen.tell(p, "**Hold the item** you want to bind."); return 0; }
            boolean on = !Soulbound.is(s);
            Soulbound.bind(s, on);
            Fallen.tell(p, Soulbound.is(s) ? "**Soulbound.** {+Nobody can loot it from your body.}" : "**Not soulbound any more.**");
            return 1;
        }));
        e.getDispatcher().register(root.then(admin));
    }

    /** For testers: everything they carry is left in a body 400 blocks away, as if they had died there. */
    private static boolean far(ServerPlayer p) {
        if (SoulRun.busy(p)) return false;
        var inv = p.getInventory();
        var worn = new ItemStack[inv.getContainerSize()];
        var items = new ArrayList<ItemStack>();
        for (int i = 0; i < worn.length; i++) { worn[i] = inv.getItem(i).copy(); if (!worn[i].isEmpty()) items.add(worn[i].copy()); }
        if (items.isEmpty()) { Fallen.tell(p, "**Carry something first.**"); return false; }
        var b = Fallen.lay(p, items, worn, p.getScoreboardName() + " tested the Reaper");
        inv.clearContent();
        var l = (ServerLevel) p.level();
        int x = p.getBlockX() + 400, z = p.getBlockZ();
        l.getChunk(x >> 4, z >> 4);
        Fallen.place(b, l, new Vec3(x + .5, l.dimensionType().hasSkyLight() ? l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) : p.getY(), z + .5));
        Fallen.open(p);
        return true;
    }
}
