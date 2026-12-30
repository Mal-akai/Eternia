package eternia.hunt;

import eternia.creation.Creation;
import eternia.creation.WhiteRoom;
import eternia.fun.Fun;
import eternia.playtest.TestMenu;
import eternia.rewards.Rewards;
import eternia.text.Emphasis;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The Guild raven (GOD/Noxys, 30 Dec 2026: "a raven pet from the guild or something that delivers quests sends the proof
 * of completion and then comes back with the reward"). The first finished quest earns it. It brings each day's quests,
 * takes off with the proof of a finished one, and is back a minute later with the reward.
 *
 * <p>Everything that counts is in the player's quest data ({@link Bounties#DATA}): "raven", when it is "back", and which
 * quests are SENT. The {@link Raven} entity only shows it, so logging out, dying or changing worlds loses nothing.
 * PROVISIONAL: every number here.
 */
public final class Ravens {
    private Ravens() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, "eternia");
    static final DeferredHolder<EntityType<?>, EntityType<Raven>> RAVEN = ENTITIES.register("raven", () -> EntityType.Builder.<Raven>of(Raven::new, MobCategory.MISC)
        .sized(.4f, .6f).noSave().noSummon().fireImmune().clientTrackingRange(6).updateInterval(1).build(ResourceKey.create(Registries.ENTITY_TYPE, Hunts.id("raven"))));
    static final DeferredItem<Whistle> WHISTLE = Hunts.ITEMS.registerItem("raven_whistle", Whistle::new, () -> new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON).fireResistant());

    private static final Map<UUID, Raven> BIRDS = new HashMap<>();

    static void register(IEventBus bus) {
        ENTITIES.register(bus);
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 5 == 0) tick(p); });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) gone(p); });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> BIRDS.clear());
        NeoForge.EVENT_BUS.addListener(Ravens::commands);
        TestMenu.add("Me", "Give me the Guild raven", "It flies in with its whistle.", "raven admin give", TestMenu.CLOSE);
        TestMenu.add("Me", "Finish my quests", "Accepts and finishes every quest. The raven takes them.", "raven admin finish", TestMenu.CLOSE);
        TestMenu.add("Me", "Raven, come back now", "No waiting for the reward.", "raven admin hurry", TestMenu.CLOSE);
        TestMenu.add("Me", "Next Guild rank", "F, E, D, C, B, A, S.", "raven admin rank");
        TestMenu.add("Me", "New quests now", "Draws new daily quests.", "raven admin quests");
        if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) RavenClient.install(bus);
    }

    // ---- what is known about it ---------------------------------------------------------------------------------------

    static boolean owned(CompoundTag d) { return d.getBooleanOr("raven", false); }
    static boolean home(CompoundTag d) { return owned(d) && d.getLongOr("back", 0) == 0; }
    static String name(CompoundTag d) { String n = d.getStringOr("ravenName", ""); return n.isEmpty() ? "Your raven" : n; }
    /** The world's clock, from 1: a "back" of 0 means that the raven is home. */
    static long now(ServerPlayer p) { return p.level().getServer().overworld().getGameTime() + 1; }
    /** There and back: a minute, and 5 seconds less for every Guild rank. */
    static int trip(CompoundTag d) { return 20 * (60 - 5 * Bounties.rank(d)); }
    static int secondsAway(ServerPlayer p, CompoundTag d) { long b = d.getLongOr("back", 0); return b == 0 ? 0 : (int) Math.max(1, (b - now(p) + 19) / 20); }
    /** Out in the world as a finished character; not a ghost, not in a menu room. */
    static boolean can(ServerPlayer p) { return p.isAlive() && !p.isSpectator() && !Creation.pending(p) && !WhiteRoom.in(p); }

    static void gone(ServerPlayer p) { var b = BIRDS.remove(p.getUUID()); if (b != null) b.discard(); }
    static Raven bird(ServerPlayer p) {
        var b = BIRDS.get(p.getUUID());
        return b == null || b.isRemoved() || b.level() != p.level() || b.owner() != p ? null : b;
    }
    private static Raven show(ServerPlayer p, int mode) {
        var old = BIRDS.get(p.getUUID());
        if (old != null) old.discard();
        var b = Raven.spawn(p, mode);
        BIRDS.put(p.getUUID(), b);
        return b;
    }

    // ---- its day ------------------------------------------------------------------------------------------------------

    static void tick(ServerPlayer p) {
        if (!p.hasData(Bounties.DATA)) return;
        CompoundTag d = p.getData(Bounties.DATA);
        if (!owned(d)) return;
        var bird = bird(p);
        if (!can(p)) { if (bird != null) bird.discard(); return; }
        long back = d.getLongOr("back", 0);
        if (back > 0) {
            if (back - now(p) > 20 * 60) d.putLong("back", back = now(p));   // a clock that was set back must not keep the reward
            if (now(p) >= back && (bird == null || bird.mode() != Raven.COME)) show(p, Raven.COME).caw(1.1f);
            return;
        }
        boolean rest = d.getBooleanOr("rest", false);
        if (bird == null && !rest) bird = show(p, Raven.PERCH);
        if (d.getLongOr("day", -1) != Bounties.today(p)) {
            Bounties.board(p);
            if (!rest) { bird.caw(1.2f); p.sendOverlayMessage(Emphasis.CHAT.of(name(d) + " brought **new quests**! Use the **Raven Whistle** to read them.")); }
        }
        if ((bird == null || bird.mode() == Raven.PERCH && bird.age > 40) && Bounties.finished(p, d)) send(p, d, -1);
    }

    /** Takes off with one quest's proof (a delivery's items too), or with none (-1), and with every other finished quest. */
    static boolean send(ServerPlayer p, CompoundTag d, int slot) {
        if (!home(d) || !can(p)) return false;
        boolean any = slot >= 0 && Bounties.pack(p, d, slot);
        for (int i = 0; i < Bounties.SLOTS.length; i++) {
            var g = Bounties.goal(d, i);
            if (g != null && !g.deliver()) any |= Bounties.pack(p, d, i);
        }
        if (!any) return false;
        int trip = trip(d);
        d.putLong("back", now(p) + trip);
        var b = bird(p);
        (b == null ? show(p, Raven.PERCH) : b).leave();
        p.sendSystemMessage(Emphasis.CHAT.of("{+Quest done!} " + name(d) + " takes the news to the Guild. Your reward is here in **" + trip / 20 + " seconds**."));
        return true;
    }

    /** The bird reached the shoulder. Pays what it carries. */
    static void landed(ServerPlayer p, Raven bird) {
        CompoundTag d = p.getData(Bounties.DATA);
        bird.caw(.9f);
        if (d.getLongOr("back", 0) > 0) {
            d.putLong("back", 0L);
            var l = (ServerLevel) p.level();
            Fun.confetti(l, p.getEyePosition().add(p.getLookAngle().scale(2.5)), 40);   // not in the eyes
            l.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, .7f, 1.2f);
            if (d.getBooleanOr("fresh", false)) {
                d.remove("fresh");
                Rewards.give(p, new ItemStack(WHISTLE.get()));
                Fun.cheer(p, "YOUR OWN RAVEN!", "Use the {+Raven Whistle} to get quests **anywhere**.", 0xb684de);
                p.sendSystemMessage(Emphasis.CHAT.of("{+The Guild gave you a raven!} It **brings new quests**, **takes the proof** when you finish one, and **comes back with your reward**. **Right-click the whistle** to see your quests. **Sneak + right-click** to send the bird off to rest."));
            }
            int paid = 0;
            for (int i = 0; i < Bounties.SLOTS.length; i++) if (d.getIntOr("state" + i, 0) == Bounties.SENT) { Bounties.pay(p, d, i); paid++; }
            if (paid > 0) Fun.cheer(p, "REWARD!", "{+" + name(d) + " is back} with your **satchel** and **coins**!", 0xffdd63);
        }
        if (d.getBooleanOr("rest", false)) bird.leave();
    }

    /** The Guild gives a raven to whoever finished a first quest. */
    static void earn(ServerPlayer p, CompoundTag d) {
        if (owned(d)) return;
        d.putBoolean("raven", true);
        d.putBoolean("fresh", true);
        d.putLong("back", now(p) + 40);
    }

    static boolean carries(ServerPlayer p) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(WHISTLE.get())) return true;
        return false;
    }

    static final class Whistle extends Item {
        Whistle(Properties p) { super(p); }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
            for (String s : new String[]{"**Right-click:** read your quests.", "**Sneak + right-click:** rest, or come back.", "**Rename it** on an anvil to name your raven."}) lines.accept(Emphasis.CHAT.of(s).withColor(0xffb8b0a0));
            super.appendHoverText(stack, context, display, lines, flag);
        }
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            var stack = p.getItemInHand(hand);
            p.getCooldowns().addCooldown(stack, 10);
            blow(p, stack, p.isSecondaryUseActive());
            return InteractionResult.SUCCESS;
        }
    }

    static void blow(ServerPlayer p, ItemStack whistle, boolean sneak) {
        CompoundTag d = Bounties.board(p);
        p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 1f, 1.7f);
        if (!owned(d)) { p.sendOverlayMessage(Emphasis.CHAT.of("No raven knows you yet. **Finish 1 quest** from a **Bounty Board** first.")); return; }
        if (!can(p)) return;
        var named = whistle.get(DataComponents.CUSTOM_NAME);
        if (named != null) { String n = named.getString().replaceAll("[*{}§]", ""); d.putString("ravenName", n.substring(0, Math.min(24, n.length()))); }
        if (!sneak) { eternia.guide.Guide.mark(p, "raven"); Bounties.open(p, null); return; }
        boolean rest = !d.getBooleanOr("rest", false);
        d.putBoolean("rest", rest);
        var b = bird(p);
        if (rest && b != null && b.mode() == Raven.PERCH) b.leave();
        p.sendOverlayMessage(Emphasis.CHAT.of(name(d) + (rest ? " **rests out of sight**. It still carries your quests." : " **is back** on your shoulder.")));
    }

    private static void commands(RegisterCommandsEvent e) {
        var admin = Commands.literal("admin").requires(c -> c.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER));
        admin.then(Commands.literal("give").executes(c -> { var p = c.getSource().getPlayerOrException(); var d = Bounties.board(p); d.remove("raven"); earn(p, d); return 1; }));
        admin.then(Commands.literal("hurry").executes(c -> { var p = c.getSource().getPlayerOrException(); var d = Bounties.board(p); if (d.getLongOr("back", 0) == 0) return 0; d.putLong("back", now(p)); return 1; }));
        admin.then(Commands.literal("quests").executes(c -> { Bounties.redraw(c.getSource().getPlayerOrException()); return 1; }));
        admin.then(Commands.literal("rank").executes(c -> { var p = c.getSource().getPlayerOrException(); var d = Bounties.board(p); int r = Bounties.rank(d); if (r >= Bounties.RANKS.length - 1) return 0; Bounties.esteem(p, d, Bounties.NEEDS[r + 1] - d.getIntOr("esteem", 0)); return 1; }));
        admin.then(Commands.literal("finish").executes(c -> Bounties.finishAll(c.getSource().getPlayerOrException())));
        e.getDispatcher().register(Commands.literal("raven").then(admin));
    }
}
