package eternia.boss;

import eternia.text.Voice;
import com.mojang.brigadier.arguments.StringArgumentType;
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
    static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities("eternia");
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("eternia");
    private static final DeferredRegister<net.minecraft.world.item.CreativeModeTab> TABS = DeferredRegister.create(net.minecraft.core.registries.Registries.CREATIVE_MODE_TAB, "eternia");

    public static final DeferredHolder<EntityType<?>, EntityType<Rentfree>> RENTFREE = ENTITIES.registerEntityType("rentfree", Rentfree::new, MobCategory.MONSTER,
        b -> b.sized(2.6f, 3.4f).eyeHeight(2.2f).nameTagOffset(5f).clientTrackingRange(10).updateInterval(1));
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

    /** Calls a boss. All about it: {@link Letter}. */
    static final DeferredItem<Letter> LETTER = ITEMS.registerItem("strongly_worded_letter", Letter::new, () -> new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));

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
        LandBosses.all(); SeaBosses.all(); DeepBosses.all(); HighBosses.all(); Henchman.register(); Boss.listen(); Ladder.listen(); BossArmour.listen(); Spoils.register(bus);
        ENTITIES.register(bus); ITEMS.register(bus);
        TABS.register("bosses", () -> net.minecraft.world.item.CreativeModeTab.builder().title(Component.translatable("itemGroup.eternia.bosses")).icon(() -> new ItemStack(MOBILE_HOME.get()))
            .displayItems((params, out) -> { out.accept(MOBILE_HOME.get()); out.accept(LETTER.get()); BossSpec.each(b -> b.items.forEach(i -> out.accept(i.get()))); }).build());
        TABS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> {
            e.put(RENTFREE.get(), Rentfree.attributes().build()); Henchman.TYPES.values().forEach(t -> e.put(t.get(), Henchman.attributes()));
            BossSpec.each(b -> e.put(b.type.get(), b.attributes().build()));
            BossSpec.PROPS.values().forEach(p -> e.put(p.type().get(), Mob.createMobAttributes().add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH, 20).add(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 1).build()));
            e.put(VACANCY.get(), Mob.createMobAttributes().add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH, Vacancy.SOLID).add(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE, 1).build());
        });
        NeoForge.EVENT_BUS.addListener(Bosses::tick); NeoForge.EVENT_BUS.addListener(Henchman::roam); NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post e) -> Rush.tick(e)); NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> { LOOKING.clear(); Rush.stop(); }); NeoForge.EVENT_BUS.addListener(Bosses::commands);
        if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) BossClient.install(bus);
    }

    // ---- being found ------------------------------------------------------------------------------------------
    /** A world this young is left alone; ticks between tries, one in so many of them works, ticks before the same player meets another, distances. */
    static final long YOUNG = 24000, TRY = 1200, AGAIN = 24000; static final int ONE_IN = 4, HUNTED = 2, NEAR = 20, FAR = 52, HEARD = 96;
    /** Ticks before the same player, or anybody who was near, meets any other boss, and how near no second one turns up. */
    static final long PAUSE = 24000; static final int APART = 160;
    static final String NEXT = "eternia_rentfree_next", ANY = "eternia_boss_next";

    /** Everything that counts as a boss here, Rentfree included. */
    public static boolean is(net.minecraft.world.entity.Entity e) { return e instanceof Boss || e instanceof Rentfree; }

    static void tick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel w)) return; look(w); if (w.getGameTime() % TRY != 600) return;
        if (w.getGameTime() < YOUNG || w.getDifficulty() == Difficulty.PEACEFUL) return;
        for (ServerPlayer p : List.copyOf(w.players())) if (p.isAlive() && !p.isSpectator() && w.getRandom().nextInt(hunted(w, p) ? HUNTED : ONE_IN) == 0 && free(w, p)) come(w, p);
    }
    /** Whether this player has a price of the Guild for a boss of this world: that one comes first and sooner. */
    private static boolean hunted(ServerLevel w, ServerPlayer p) { var b = BossSpec.ALL.get(eternia.hunt.Bounties.wanted(p)); return b != null && b.dimension == w.dimension(); }
    static boolean free(ServerLevel w, ServerPlayer p) { return w.getGameTime() + (hunted(w, p) ? PAUSE / 2 : 0) >= p.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG).getLongOr(ANY, 0) && w.getEntitiesOfClass(Mob.class, new AABB(p.blockPosition()).inflate(APART, 96, APART), Bosses::is).isEmpty(); }
    /** One of those that fit here turns up near this player, most often one near their own strength. */
    private static void come(ServerLevel w, ServerPlayer p) {
        var all = new java.util.ArrayList<BossSpec>(); BossSpec.each(b -> { if (b.place != null && b.dimension == w.dimension()) all.add(b); });
        if (w.dimension() == Level.OVERWORLD) all.add(null);          // Rentfree, who was here before there were specs
        int mine = Ladder.strength(p); var turn = new java.util.HashMap<BossSpec, Double>(); for (BossSpec b : all) turn.put(b, Ladder.order(b == null ? Ladder.RENTFREE : b.level(), mine, w.getRandom().nextDouble())); var hunt = BossSpec.ALL.get(eternia.hunt.Bounties.wanted(p)); if (hunt != null) turn.replace(hunt, -1.0); all.sort(java.util.Comparator.comparingDouble(turn::get));
        LOOKING.put(p.getUUID(), new Search(w, all.iterator()));
    }
    /** Looking for room for seventy bosses takes too long for one tick, so it goes on over the next ones. */
    private record Search(ServerLevel in, java.util.Iterator<BossSpec> left) { }
    private static final java.util.Map<java.util.UUID, Search> LOOKING = new java.util.HashMap<>(); private static final long BUDGET = 2_000_000;
    private static void look(ServerLevel w) {
        if (LOOKING.isEmpty()) return; long start = System.nanoTime();
        for (var it = LOOKING.entrySet().iterator(); it.hasNext(); ) {
            var x = it.next(); var s = x.getValue(); if (s.in != w) continue;
            var p = w.getServer().getPlayerList().getPlayer(x.getKey()); boolean over = p == null || p.level() != w || !p.isAlive() || !free(w, p);   // a friend's search may have found one meanwhile
            while (!over) {
                if (!s.left.hasNext()) { over = true; break; }
                BossSpec b = s.left.next(); over = b == null ? meet(w, p) != null : meet(w, p, b) != null;
                if (System.nanoTime() - start > BUDGET) break;
            }
            if (over) it.remove(); if (System.nanoTime() - start > BUDGET) return;
        }
    }
    static void note(ServerPlayer p, String key, long until, ServerLevel w) {
        var kept = p.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG); kept.putLong(key, until); p.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept); pause(p, w);
    }
    /** Everybody near this player waits for the next boss: one for the whole group, otherwise every friend would bring the next as soon as the last is gone. */
    static void pause(ServerPlayer p, ServerLevel w) {
        for (ServerPlayer q : w.players()) if (q == p || q.distanceToSqr(p) < APART * APART) { var kept = q.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG); kept.putLong(ANY, w.getGameTime() + PAUSE); q.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept); }
    }
    /** Looks for a fitting place near this player and lets this boss turn up there. */
    static Boss meet(ServerLevel w, ServerPlayer p, BossSpec b) {
        String key = "eternia_boss_next_" + b.id;
        if (!b.id.equals(eternia.hunt.Bounties.wanted(p)) && w.getGameTime() < p.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG).getLongOr(key, 0)) return null;
        BlockPos at = b.place.find(b, w, p, w.getRandom()); if (at == null || !w.isPositionEntityTicking(at)) return null;
        Boss it = arrive(w, Vec3.atBottomCenterOf(at), b); if (it == null) return null;
        note(p, key, w.getGameTime() + AGAIN, w);
        for (var q : w.players()) if (q.position().distanceTo(it.position()) < HEARD) Voice.WORLD.say(b.title, b.words.replace("{way}", way(q.position(), at)) + Ladder.verdict(b.level(), q)).to(q);
        return it;
    }
    /** Puts a boss here, with its entrance. For a room that keeps one, call {@link Boss#hold} on it after. */
    public static Boss arrive(ServerLevel w, Vec3 at, BossSpec b) {
        Boss it = b.type.get().create(w, EntitySpawnReason.EVENT); if (it == null) return null;
        float yaw = w.getRandom().nextInt(360); it.snapTo(at.x, at.y, at.z, yaw, 0); it.setYBodyRot(yaw); it.setYHeadRot(yaw); it.den = at; it.begin(Boss.ARRIVE);
        return w.addFreshEntity(it) ? it : null;
    }
    /** Looks for a beach near this player and lets one dig itself out there. */
    static Rentfree meet(ServerLevel w, ServerPlayer p) {
        var kept = p.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG); long now = w.getGameTime();
        if (now < kept.getLongOr(NEXT, 0) || !w.getEntitiesOfClass(Rentfree.class, new AABB(p.blockPosition()).inflate(160, 80, 160)).isEmpty()) return null;
        RandomSource rng = w.getRandom();
        for (int i = 0; i < 40; i++) {
            double a = rng.nextDouble() * Math.PI * 2, r = NEAR + rng.nextDouble() * (FAR - NEAR);
            BlockPos at = top(w, p.blockPosition().offset((int) (Math.cos(a) * r), 0, (int) (Math.sin(a) * r)));
            if (!w.isPositionEntityTicking(at) || !eternia.world.Loaded.biome(w, at).is(Tags.Biomes.IS_BEACH) || Math.abs(at.getY() - p.getY()) > 24 || !fits(w, at)) continue;
            Rentfree c = arrive(w, Vec3.atBottomCenterOf(at)); if (c == null) return null;
            note(p, NEXT, now + AGAIN, w);
            for (var q : w.players()) if (q.position().distanceTo(c.position()) < HEARD)
                Voice.WORLD.say("A house just walked past", "**Something is house hunting** on the beach to the **" + way(q.position(), at) + "**." + Ladder.verdict(Ladder.RENTFREE, q)).to(q);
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
    static String way(Vec3 from, BlockPos to) {
        double dx = to.getX() + .5 - from.x, dz = to.getZ() + .5 - from.z;
        String ns = Math.abs(dz) * 2 < Math.abs(dx) ? "" : dz > 0 ? "south" : "north", ew = Math.abs(dx) * 2 < Math.abs(dz) ? "" : dx > 0 ? "east" : "west";
        return ns + (ns.isEmpty() || ew.isEmpty() ? "" : "-") + ew;
    }
    /** One digs itself out here, with a home on its back and two spare ones beside it. */
    static Rentfree arrive(ServerLevel w, Vec3 at) {
        Rentfree c = RENTFREE.get().create(w, EntitySpawnReason.EVENT); if (c == null) return null;
        float yaw = w.getRandom().nextInt(360); c.snapTo(at.x, at.y, at.z, yaw, 0); c.setYBodyRot(yaw); c.setYHeadRot(yaw);
        c.home(Home.of(1 + w.getRandom().nextInt(3))); c.begin(Rentfree.Move.ARRIVE);
        if (!w.addFreshEntity(c)) return null;
        c.furnish(w); return c;
    }

    /** /boss summon | stun | hurt | wake | move, and evict and home for Rentfree, for operators. */
    private static void commands(RegisterCommandsEvent event) {
        var summon = Commands.literal("summon").then(Commands.literal("rentfree").executes(c -> arrive(c.getSource().getLevel(), c.getSource().getPosition()) == null ? 0 : 1));
        BossSpec.each(b -> summon.then(Commands.literal(b.id).executes(c -> arrive(c.getSource().getLevel(), c.getSource().getPosition(), b) == null ? 0 : 1)));
        var hench = Commands.literal("henchman"); BossSpec.each(b -> hench.then(Commands.literal(b.id).executes(c -> { var at = c.getSource().getPosition(); var w = c.getSource().getLevel(); return Henchman.arrive(w, at, Henchman.fitting(w, BlockPos.containing(at), b), b) == null ? 0 : 1; })
            .then(Commands.argument("kind", StringArgumentType.word()).suggests((c, s) -> { for (var k : Henchman.Kind.values()) s.suggest(k.id); return s.buildFuture(); }).executes(c -> { for (var k : Henchman.Kind.values()) if (k.id.equals(StringArgumentType.getString(c, "kind"))) return Henchman.arrive(c.getSource().getLevel(), c.getSource().getPosition(), k, b) == null ? 0 : 1; return 0; }))));
        event.getDispatcher().register(Commands.literal("boss").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(summon).then(hench)
            .then(Commands.literal("rush").then(Commands.argument("level", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, Ladder.TOP)).executes(c -> { String why = Rush.start(c.getSource().getLevel(), c.getSource().getPlayerOrException(), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "level")); if (!why.isEmpty()) c.getSource().sendFailure(Component.literal(why.replace("*", ""))); return why.isEmpty() ? 1 : 0; })))
            .then(Commands.literal("ladder").executes(c -> { var steps = Ladder.steps(); c.getSource().sendSuccess(() -> Component.literal("Level and boss: " + String.join(", ", steps)), false); return steps.size(); }))
            .then(Commands.literal("stun").executes(c -> others(c.getSource().getLevel(), b -> b.stun(100))))
            .then(Commands.literal("hurt").executes(c -> others(c.getSource().getLevel(), b -> b.setHealth(b.getHealth() * .5f))))
            .then(Commands.literal("wake").executes(c -> { for (var p : c.getSource().getServer().getPlayerList().getPlayers()) { var kept = p.getPersistentData().getCompoundOrEmpty(Player.PERSISTED_NBT_TAG); for (String k : List.copyOf(kept.keySet())) if (k.startsWith("eternia_boss_next") || k.equals(NEXT)) kept.remove(k); } return 1; }))
            .then(Commands.literal("evict").executes(c -> each(c.getSource().getLevel(), r -> r.evict(c.getSource().getLevel()))))
            .then(Commands.literal("home").then(Commands.argument("name", StringArgumentType.word()).executes(c -> each(c.getSource().getLevel(), r -> { for (Home h : Home.values()) if (h.id.equals(StringArgumentType.getString(c, "name"))) r.home(h); }))))
            .then(Commands.literal("move").then(Commands.argument("name", StringArgumentType.word()).executes(c -> each(c.getSource().getLevel(), r -> { for (var m : Rentfree.Move.values()) if (m.name().toLowerCase(Locale.ROOT).equals(StringArgumentType.getString(c, "name"))) r.begin(m); })
                + others(c.getSource().getLevel(), b -> { for (var m : b.moves()) if (m.id().equals(StringArgumentType.getString(c, "name"))) b.begin(m); })))));
    }
    private static int others(ServerLevel w, Consumer<Boss> work) {
        var all = new java.util.ArrayList<Boss>(); for (var e : w.getAllEntities()) if (e instanceof Boss b && b.isAlive()) all.add(b);
        all.forEach(work); return all.size();
    }
    private static int each(ServerLevel w, Consumer<Rentfree> work) {
        var all = new java.util.ArrayList<Rentfree>(); for (var e : w.getAllEntities()) if (e instanceof Rentfree r && r.isAlive()) all.add(r);
        all.forEach(work); return all.size();
    }
}
