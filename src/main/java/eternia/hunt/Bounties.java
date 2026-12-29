package eternia.hunt;

import eternia.rewards.Rewards;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Bounty board goals (eternia/registry/bounties.json). Every player has one goal per slot, drawn from the world
 * seed, the player and the Minecraft day. Unaccepted and paid goals change each day; an accepted goal stays until it
 * is paid or given up. Hunts count the player's own kills (not spawner mobs, like satchel drops); deliveries are
 * handed over when claimed. Each goal pays one satchel and ordinary minted coins.
 * PROVISIONAL BALANCE: goals, counts and rewards are first playtest values.
 */
public final class Bounties {
    private Bounties() {}

    static final String[] SLOTS = {"common", "uncommon", "rare", "epic"};
    static final int OFFERED = 0, ACTIVE = 1, PAID = 2;
    static final int DAY = 24000;

    record Goal(String id, String slot, boolean hunt, String name, List<Identifier> targets, String item, int count, Rewards.Tier reward) {
        boolean wants(ItemStack s) {
            return !hunt && (item.startsWith("#") ? s.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, Identifier.parse(item.substring(1))))
                : BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals(item));
        }
        /** What to do, in words: "Slay 2: Harpy, Griffon" or "Deliver 3 Owlbear Hide". */
        String task() {
            if (hunt) return "Slay " + count + ": " + String.join(", ", targets.stream().map(t -> BuiltInRegistries.ENTITY_TYPE.getValue(t).getDescription().getString()).toList());
            String what = switch (item) { case "#eternia:motes" -> "elemental motes of any kind"; case "#eternia:apex_parts" -> "trophies (chimera, hydra, behir, purple worm or roc)";
                default -> new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(item))).getHoverName().getString(); };
            return "Deliver " + count + " " + what;
        }
    }

    static final Map<String, Goal> ALL = load();

    private static Map<String, Goal> load() {
        var out = new LinkedHashMap<String, Goal>();
        for (var el : Parts.registry("bounties.json").getAsJsonArray("bounties")) {
            var o = el.getAsJsonObject();
            var targets = new ArrayList<Identifier>();
            if (o.has("targets")) for (var t : o.getAsJsonArray("targets")) targets.add(Identifier.parse(t.getAsString()));
            String id = o.get("id").getAsString();
            out.put(id, new Goal(id, o.get("slot").getAsString(), o.get("kind").getAsString().equals("hunt"), o.get("name").getAsString(), List.copyOf(targets),
                o.has("item") ? o.get("item").getAsString() : "", o.get("count").getAsInt(), Rewards.Tier.valueOf(o.get("reward").getAsString().toUpperCase(Locale.ROOT))));
        }
        return out;
    }

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "eternia");
    /** The player's board: the day it was drawn, then goal, state and progress per slot. Kept on death. */
    static final Supplier<AttachmentType<CompoundTag>> DATA = ATTACHMENTS.register("bounties",
        () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC.fieldOf("bounties")).copyOnDeath().build());

    public static void forget(ServerPlayer p) { p.removeData(DATA); }

    static void register(IEventBus bus) {
        ATTACHMENTS.register(bus);
        bus.addListener((RegisterPayloadHandlersEvent e) -> {
            var r = e.registrar("1");
            r.playToClient(BountySync.TYPE, BountySync.CODEC, (m, c) -> BountyScreen.receive(m));
            r.playToServer(BountyAction.TYPE, BountyAction.CODEC, Bounties::action);
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Bounties::slain);   // last, so a prevented death never counts
    }

    static long today(ServerPlayer p) { return p.level().getServer().overworld().getGameTime() / DAY; }

    /** The player's goals, with a new day's goals drawn first where they are due. */
    static CompoundTag board(ServerPlayer p) {
        CompoundTag d = p.getData(DATA);
        long day = today(p);
        boolean fresh = d.getLongOr("day", -1L) != day;
        for (int i = 0; i < SLOTS.length; i++) {
            Goal old = ALL.get(d.getStringOr("goal" + i, ""));
            if (old != null && (!fresh || d.getIntOr("state" + i, OFFERED) == ACTIVE)) continue;
            put(d, i, draw(p, day, i, old), OFFERED, 0);
        }
        d.putLong("day", day);
        return d;
    }

    static void put(CompoundTag d, int slot, Goal g, int state, int have) { d.putString("goal" + slot, g.id()); d.putInt("state" + slot, state); d.putInt("have" + slot, have); }

    /** Picks a slot's goal for a day, never the same one twice in a row. */
    static Goal draw(ServerPlayer p, long day, int slot, Goal last) {
        var pool = ALL.values().stream().filter(g -> g.slot().equals(SLOTS[slot]) && g != last).toList();
        var r = new Random(((ServerPlayer) p).level().getServer().overworld().getSeed() ^ p.getUUID().hashCode() * 341873128712L ^ day * 132897987541L ^ slot * 42317861L);
        r.nextInt();
        return pool.get(r.nextInt(pool.size()));
    }

    static int have(ServerPlayer p, CompoundTag d, int slot, Goal g) {
        if (d.getIntOr("state" + slot, OFFERED) == PAID) return g.count();
        if (g.hunt()) return Math.min(g.count(), d.getIntOr("have" + slot, 0));
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize() && n < g.count(); i++) { ItemStack s = p.getInventory().getItem(i); if (g.wants(s)) n += s.getCount(); }
        return Math.min(g.count(), n);
    }

    static void open(ServerPlayer p, BlockPos pos) {
        CompoundTag d = board(p);
        var rows = new ArrayList<BountySync.Row>();
        for (int i = 0; i < SLOTS.length; i++) {
            Goal g = ALL.get(d.getStringOr("goal" + i, ""));
            rows.add(new BountySync.Row(g.name(), g.task(), g.reward().ordinal(), d.getIntOr("state" + i, OFFERED), have(p, d, i, g), g.count()));
        }
        int left = (int) ((DAY - p.level().getServer().overworld().getGameTime() % DAY) / 20);
        PacketDistributor.sendToPlayer(p, new BountySync(pos, left, rows));
    }

    private static void action(BountyAction a, IPayloadContext ctx) {
        if (!(ctx.player() instanceof ServerPlayer p) || !p.isAlive() || p.isSpectator()) return;
        if (!p.level().isLoaded(a.pos()) || p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(a.pos())) > 100 || !p.level().getBlockState(a.pos()).is(Hunts.BOARD.get())) return;
        act(p, a.slot(), a.kind());
        open(p, a.pos());
    }

    /** Applies one board action. Returns whether anything changed. */
    static boolean act(ServerPlayer p, int slot, int kind) {
        if (slot < 0 || slot >= SLOTS.length) return false;
        CompoundTag d = board(p);
        Goal g = ALL.get(d.getStringOr("goal" + slot, ""));
        int state = d.getIntOr("state" + slot, OFFERED);
        switch (kind) {
            case BountyAction.ACCEPT -> { if (state != OFFERED) return false; put(d, slot, g, ACTIVE, 0); eternia.guide.Guide.mark(p, "job"); }
            case BountyAction.ABANDON -> { if (state != ACTIVE) return false; put(d, slot, g, OFFERED, 0); }
            case BountyAction.CLAIM -> {
                if (state != ACTIVE || have(p, d, slot, g) < g.count()) return false;
                if (!g.hunt()) take(p, g::wants, g.count());
                put(d, slot, g, PAID, 0);
                eternia.guide.Guide.mark(p, "paid");
                Rewards.give(p, Rewards.satchel(g.reward()));
                int pay=eternia.economy.Money.bountyValue(g.reward().ordinal());
                eternia.economy.Money.reward(p,pay);
                p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, .7f, 1.2f);
                p.sendSystemMessage(Component.literal("Bounty paid: " + g.name() + ". You earned 1 " + g.reward().title() + " Satchel and " + eternia.economy.Money.format(pay) + " coins!").withStyle(g.reward().color));
            }
            default -> { return false; }
        }
        return true;
    }

    private static void take(ServerPlayer p, Predicate<ItemStack> what, int n) {
        for (int i = 0; i < p.getInventory().getContainerSize() && n > 0; i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (!what.test(s)) continue;
            int k = Math.min(n, s.getCount());
            s.shrink(k); n -= k;
        }
        p.getInventory().setChanged();
    }

    private static void slain(LivingDeathEvent e) { if (e.getSource().getEntity() instanceof ServerPlayer p) credit(p, e.getEntity()); }

    static void credit(ServerPlayer p, LivingEntity dead) {
        if (dead instanceof Mob m && (m.getSpawnType() == EntitySpawnReason.SPAWNER || m.getSpawnType() == EntitySpawnReason.TRIAL_SPAWNER)) return;
        if (!p.hasData(DATA)) return;
        CompoundTag d = p.getData(DATA);
        Identifier type = BuiltInRegistries.ENTITY_TYPE.getKey(dead.getType());
        for (int i = 0; i < SLOTS.length; i++) {
            Goal g = ALL.get(d.getStringOr("goal" + i, ""));
            int have = d.getIntOr("have" + i, 0);
            if (g == null || !g.hunt() || d.getIntOr("state" + i, OFFERED) != ACTIVE || have >= g.count() || !g.targets().contains(type)) continue;
            d.putInt("have" + i, ++have);
            boolean done = have >= g.count();
            p.sendOverlayMessage(Component.literal(g.name() + ": " + have + "/" + g.count() + (done ? ". Return to a bounty board for your reward!" : "")).withStyle(done ? ChatFormatting.GOLD : ChatFormatting.YELLOW));
        }
    }
}
