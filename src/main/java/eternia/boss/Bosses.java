package eternia.boss;

import com.mojang.brigadier.arguments.StringArgumentType;
import eternia.text.Emphasis;
import eternia.world.Seasons;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Bosses, the lowest tier of docs/lore/BEASTS.md: registration, how they are found, their items and the operator
 * commands. Unlike a mythical beast a boss is not one of a kind: every player near a beach can meet a Rentfree once a day.
 */
public final class Bosses {
    private Bosses() {}
    private static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities("eternia");
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("eternia");

    public static final DeferredHolder<EntityType<?>, EntityType<Rentfree>> RENTFREE = ENTITIES.registerEntityType("rentfree", Rentfree::new, MobCategory.MONSTER,
        b -> b.sized(2.6f, 3.4f).eyeHeight(2.2f).clientTrackingRange(10).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<Vacancy>> VACANCY = ENTITIES.registerEntityType("vacancy", Vacancy::new, MobCategory.MISC,
        b -> b.sized(2.4f, 3f).fireImmune().clientTrackingRange(8).updateInterval(1));

    /** Ticks inside, ticks until it can be used again. PROVISIONAL BALANCE. */
    static final int INSIDE = 60, REBUILD = 900;
    static final DeferredItem<Item> MOBILE_HOME = ITEMS.registerItem("mobile_home", p -> new Item(p) {
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
            if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
            if (shelter(p) == null) return InteractionResult.FAIL;
            p.getCooldowns().addCooldown(stack, REBUILD);
            return InteractionResult.SUCCESS;
        }
        @Override public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
            out.accept(Component.literal("The crab's name is still on the mailbox.").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            for (String l : List.of("Use: hide in a house for 3 seconds and take 80% less damage.", "You can hardly move inside. Every 45 seconds.")) out.accept(Component.literal(l).withStyle(ChatFormatting.BLUE));
        }
    }, () -> new Item.Properties().stacksTo(1).rarity(Rarity.RARE));

    /** Puts a house round a player for a moment. */
    static Vacancy shelter(ServerPlayer p) {
        ServerLevel w = p.level(); Vacancy v = VACANCY.get().create(w, EntitySpawnReason.EVENT);
        if (v == null) return null;
        v.home(Home.of(1 + w.getRandom().nextInt(3))); v.snapTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0); v.setYBodyRot(p.getYRot()); v.setYHeadRot(p.getYRot()); v.wear(p, INSIDE);
        if (!w.addFreshEntity(v)) return null;
        p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, INSIDE, 3, false, false)); p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, INSIDE, 5, false, false));
        w.playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_TURTLE.value(), SoundSource.PLAYERS, 2, .6f);
        return v;
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus); ITEMS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(RENTFREE.get(), Rentfree.attributes().build());
            e.put(VACANCY.get(), Mob.createMobAttributes().add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH, Vacancy.SOLID).add(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 1).build());
        });
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e) -> { if (e.getTabKey().identifier().toString().equals("eternia:mythical")) e.accept(MOBILE_HOME.get()); });
        NeoForge.EVENT_BUS.addListener(Bosses::tick); NeoForge.EVENT_BUS.addListener(Bosses::commands);
        if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) BossClient.install(bus);
    }

    // ---- being found ------------------------------------------------------------------------------------------
    /** A world this young is left alone; ticks between tries, one in so many of them works, ticks before the same player meets another, distances. */
    static final long YOUNG = 24000, TRY = 1200, AGAIN = 24000; static final int ONE_IN = 4, NEAR = 20, FAR = 52, HEARD = 96;
    private static final String NEXT = "eternia_rentfree_next";

    static void tick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel w) || w.dimension() != Level.OVERWORLD || w.getGameTime() % TRY != 600) return;
        if (w.getGameTime() < YOUNG || w.getDifficulty() == Difficulty.PEACEFUL) return;
        for (ServerPlayer p : List.copyOf(w.players())) if (p.isAlive() && !p.isSpectator() && w.getRandom().nextInt(ONE_IN) == 0) meet(w, p);
    }
    /** Looks for a beach near this player and lets one dig itself out there. */
    static Rentfree meet(ServerLevel w, ServerPlayer p) {
        var kept = p.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG); long now = w.getGameTime();
        if (now < kept.getLongOr(NEXT, 0) || !w.getEntitiesOfClass(Rentfree.class, new AABB(p.blockPosition()).inflate(160, 80, 160)).isEmpty()) return null;
        RandomSource rng = w.getRandom();
        for (int i = 0; i < 40; i++) {
            double a = rng.nextDouble() * Math.PI * 2, r = NEAR + rng.nextDouble() * (FAR - NEAR);
            BlockPos at = top(w, p.blockPosition().offset((int) (Math.cos(a) * r), 0, (int) (Math.sin(a) * r)));
            if (!w.isPositionEntityTicking(at) || !w.getBiome(at).is(Tags.Biomes.IS_BEACH) || Math.abs(at.getY() - p.getY()) > 24 || !fits(w, at)) continue;
            Rentfree c = arrive(w, Vec3.atBottomCenterOf(at)); if (c == null) return null;
            kept.putLong(NEXT, now + AGAIN); p.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
            for (var q : w.players()) if (q.position().distanceTo(c.position()) < HEARD)
                q.sendSystemMessage(Emphasis.CHAT.of("A house just walked past. **Something is house hunting** on the beach to the **" + way(q.position(), at) + "**.").withColor(0xffc09a));
            return c;
        }
        return null;
    }
    private static BlockPos top(ServerLevel w, BlockPos p) { return p.atY(w.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ())); }
    /** Dry, fairly level sand with nothing built on it. */
    static boolean fits(ServerLevel w, BlockPos at) {
        for (int x = -2; x <= 2; x += 2) for (int z = -2; z <= 2; z += 2) {
            BlockPos q = at.offset(x, 0, z); if (!eternia.world.Loaded.at(w, q)) return false; q = top(w, q);
            if (Math.abs(q.getY() - at.getY()) > 1 || !w.getFluidState(q.below()).isEmpty()) return false;
        }
        return w.canSeeSky(at) && Seasons.natural(w, at);
    }
    private static String way(Vec3 from, BlockPos to) {
        double dx = to.getX() + .5 - from.x, dz = to.getZ() + .5 - from.z;
        return (Math.abs(dz) * 2 < Math.abs(dx) ? "" : dz > 0 ? "south" : "north") + (Math.abs(dx) * 2 < Math.abs(dz) ? "" : dx > 0 ? "east" : "west");
    }
    /** One digs itself out here, with a home on its back and two spare ones beside it. */
    static Rentfree arrive(ServerLevel w, Vec3 at) {
        Rentfree c = RENTFREE.get().create(w, EntitySpawnReason.EVENT); if (c == null) return null;
        float yaw = w.getRandom().nextInt(360); c.snapTo(at.x, at.y, at.z, yaw, 0); c.setYBodyRot(yaw); c.setYHeadRot(yaw);
        c.home(Home.of(1 + w.getRandom().nextInt(3))); c.begin(Rentfree.Move.ARRIVE);
        if (!w.addFreshEntity(c)) return null;
        c.furnish(w); return c;
    }

    /** /boss summon rentfree | evict | move, for operators. */
    private static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("boss").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("summon").then(Commands.literal("rentfree").executes(c -> arrive(c.getSource().getLevel(), c.getSource().getPosition()) == null ? 0 : 1)))
            .then(Commands.literal("evict").executes(c -> each(c.getSource().getLevel(), r -> r.evict(c.getSource().getLevel()))))
            .then(Commands.literal("home").then(Commands.argument("name", StringArgumentType.word()).executes(c -> each(c.getSource().getLevel(), r -> { for (Home h : Home.values()) if (h.id.equals(StringArgumentType.getString(c, "name"))) r.home(h); }))))
            .then(Commands.literal("move").then(Commands.argument("name", StringArgumentType.word()).executes(c -> each(c.getSource().getLevel(), r -> { for (var m : Rentfree.Move.values()) if (m.name().toLowerCase(Locale.ROOT).equals(StringArgumentType.getString(c, "name"))) r.begin(m); })))));
    }
    private static int each(ServerLevel w, Consumer<Rentfree> work) {
        var all = new java.util.ArrayList<Rentfree>(); for (var e : w.getAllEntities()) if (e instanceof Rentfree r && r.isAlive()) all.add(r);
        all.forEach(work); return all.size();
    }
}
