package eternia.story;

import eternia.city.Capital;
import eternia.city.Citizens;
import eternia.creature.Creatures;
import eternia.economy.Money;
import eternia.folk.StoryTalk;
import eternia.fun.Fun;
import eternia.hunt.Bounties;
import eternia.playtest.TestMenu;
import eternia.rewards.Rewards;
import eternia.text.Emphasis;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * The main story, one chapter at a time and every player at their own pace. What happens is written in {@link Plot}; this
 * keeps where a player is, sees a step being done, sends the creatures that belong to it and shows the way to what is next.
 * Players on the same step help each other: a beaten creature counts for all of them nearby.
 */
public final class Story {
    private Story() {}
    /** On creatures of the story: they may enter the city and fight there, and they never stay. */
    public static final String FOE = "eternia_story";
    private static final int GOLD = 0xffce71, AT_ONCE = 4;
    /** A new player gets this long to look around before the story finds them (ticks). */
    private static final int SETTLED = 1200;
    /** How near a fight's place creatures appear, how near to a beaten one counts, and where the last player on the step is too far. */
    private static final double FIGHT = 16, CREDIT = 24, GONE = 40, SPOT = 2.5, DOOR = 5;

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "eternia");
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("eternia");
    /** "chapter" and "step" by number, "begun", "n" and "mask" (how far the step is), "beat" (from 1, in a scene), "picks" (answers by step). */
    private static final Supplier<AttachmentType<CompoundTag>> DATA = ATTACHMENTS.register("story",
        () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC.fieldOf("story")).copyOnDeath().sync((holder, to) -> holder == to, ByteBufCodecs.COMPOUND_TAG).build());
    public static final DeferredItem<Item> ROSE = ITEMS.registerItem("ember_rose", EmberRose::new, () -> new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant());

    /** Client to server: show me the way. */
    public record Way() implements CustomPacketPayload {
        public static final Type<Way> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "story_way"));
        static final StreamCodec<io.netty.buffer.ByteBuf, Way> CODEC = StreamCodec.unit(new Way());
        @Override public Type<Way> type() { return TYPE; }
    }

    /** When the next moment of a scene comes, and who held sneak a tick ago. */
    private static final Map<UUID, Long> BEATS = new HashMap<>();
    private static final Map<UUID, Boolean> DOWN = new HashMap<>();
    private static final Map<String, List<BlockPos>> TRAILS = new HashMap<>();
    /** Launch test only: where things are, in a world without Veyr. */
    public static Function<String, BlockPos> stage;
    /** Launch test only: what a few seconds of play do, without waiting for a scene. */
    public static void pass(ServerPlayer p) { p.tickCount = 0; BEATS.replace(p.getUUID(), 0L); tick(p); fights(p.level()); }

    public static void register(IEventBus bus) {
        ATTACHMENTS.register(bus);
        ITEMS.register(bus);
        bus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").playToServer(Way.TYPE, Way.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) way(p); }));
        var game = NeoForge.EVENT_BUS;
        game.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p) tick(p); });
        game.addListener((ServerTickEvent.Post e) -> { if (e.getServer().getTickCount() % 20 == 0) fights(e.getServer().overworld()); });
        game.addListener(net.neoforged.bus.api.EventPriority.LOWEST, (LivingDeathEvent e) -> { if (e.getEntity().entityTags().contains(FOE) && e.getEntity().level() instanceof ServerLevel l) beaten(l, e.getEntity()); });
        game.addListener((EntityJoinLevelEvent e) -> { if (e.loadedFromDisk() && e.getEntity().entityTags().contains(FOE)) e.setCanceled(true); });
        game.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { BEATS.remove(e.getEntity().getUUID()); DOWN.remove(e.getEntity().getUUID()); });
        game.addListener(Story::commands);
        TestMenu.add("World", "Story: next step", "Finishes the step you are on, with everything it gives.", "story admin next", TestMenu.CLOSE);
        TestMenu.add("World", "Story: start over", "Forgets the whole story, and starts chapter 1.", "story admin reset", TestMenu.CLOSE);
    }

    // ---- where a player is. Works on both sides; a client only knows its own ----

    private static CompoundTag data(Player p) { return p.getData(DATA); }
    public static int chapterNumber(Player p) { return data(p).getIntOr("chapter", 0); }
    /** The chapter a player is in or can begin, or null after the last one. */
    public static Plot.Chapter chapter(Player p) { int c = chapterNumber(p); return c < Plot.CHAPTERS.size() ? Plot.CHAPTERS.get(c) : null; }
    public static boolean begun(Player p) { return data(p).getBooleanOr("begun", false); }
    public static int stepNumber(Player p) { return data(p).getIntOr("step", 0); }
    /** The step a player is on, or null outside a chapter. */
    public static Plot.Step step(Player p) { var c = chapter(p); int s = stepNumber(p); return c != null && begun(p) && s < c.steps().size() ? c.steps().get(s) : null; }
    /** The step is done and its scene is playing. */
    public static boolean watching(Player p) { return data(p).getIntOr("beat", 0) > 0; }
    /** What a player can do something about just now, or null. */
    private static Plot.Step now(Player p) { return watching(p) ? null : step(p); }
    /** How much of the step is done. */
    public static int count(Player p) { var s = step(p); return s == null ? 0 : s.kind().equals("trail") ? Integer.bitCount(data(p).getIntOr("mask", 0)) : data(p).getIntOr("n", 0); }
    public static String pick(Player p, String step) { return data(p).getCompoundOrEmpty("picks").getStringOr(step, ""); }
    /** The person of Veyr to talk to now, by their id, or "". */
    public static String target(Player p) { var s = now(p); return s != null && s.kind().equals("talk") ? s.to() : ""; }
    /** What is done, including the step whose scene is playing. */
    public static boolean done(Player p, String step) {
        int c = chapterNumber(p);
        for (int i = 0; i < Plot.CHAPTERS.size() && i <= c; i++) { var steps = Plot.CHAPTERS.get(i).steps(); for (int k = 0; k < steps.size(); k++) if (steps.get(k).id().equals(step)) return i < c || k < stepNumber(p) || k == stepNumber(p) && watching(p); }
        return false;
    }
    /** Something this person says because of what the player did, or null. */
    public static String echo(ServerPlayer p, String who) {
        var fit = Plot.ECHOES.getOrDefault(who, List.of()).stream().filter(e -> done(p, e.after()) && (e.pick().isEmpty() || e.pick().equals(pick(p, e.after())))).toList();
        return fit.isEmpty() ? null : fit.get(p.getRandom().nextInt(fit.size())).say();
    }
    private static void save(ServerPlayer p, java.util.function.Consumer<CompoundTag> change) { var t = data(p).copy(); change.accept(t); p.setData(DATA, t); }
    public static void forget(ServerPlayer p) { p.removeData(DATA); BEATS.remove(p.getUUID()); DOWN.remove(p.getUUID()); }
    public static boolean holdsRose(Player p) { return p.getMainHandItem().is(ROSE.get()) || p.getOffhandItem().is(ROSE.get()); }

    // ---- a step is done ----

    /** Begins the chapter that waits for this player. */
    static void begin(ServerPlayer p) {
        var c = chapter(p); if (c == null || begun(p)) return;
        save(p, t -> t.putBoolean("begun", true));
        Fun.cheer(p, c.title().toUpperCase(java.util.Locale.ROOT), c.about(), GOLD);
        p.sendSystemMessage(Emphasis.CHAT.of("**Chapter " + (chapterNumber(p) + 1) + ": " + c.title() + ".** " + c.about()));
        sound(p, SoundEvents.BELL_BLOCK, .6f, .7f);
        goal(p);
    }
    /** Finishes the step of this name, if the player is on it. {@code pick} is their answer, or "". */
    public static void finish(ServerPlayer p, String id, String pick) {
        var s = now(p); if (s == null || !s.id().equals(id)) return;
        save(p, t -> {
            t.remove("n"); t.remove("mask");
            if (!pick.isEmpty()) { var picks = t.getCompoundOrEmpty("picks").copy(); picks.putString(id, pick); t.put("picks", picks); }
            if (!s.scene().isEmpty()) t.putInt("beat", 1);
        });
        if (!s.gives().isEmpty()) Rewards.give(p, new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(s.gives()))));
        sound(p, SoundEvents.EXPERIENCE_ORB_PICKUP, .5f, 1.4f);
        if (s.scene().isEmpty()) advance(p); else BEATS.put(p.getUUID(), p.level().getGameTime() + s.scene().getFirst().after());
    }
    private static void advance(ServerPlayer p) {
        var c = chapter(p); if (c == null) return;
        boolean last = stepNumber(p) + 1 >= c.steps().size();
        save(p, t -> {
            t.remove("beat");
            if (last) { t.putInt("chapter", t.getIntOr("chapter", 0) + 1); t.putInt("step", 0); t.remove("begun"); }
            else t.putInt("step", t.getIntOr("step", 0) + 1);
        });
        if (!last) { goal(p); return; }
        Money.reward(p, c.coins());
        Bounties.esteem(p, c.guild());
        Rewards.give(p, Rewards.satchel(Rewards.Tier.valueOf(c.satchel())));
        Fun.cheer(p, "CHAPTER " + chapterNumber(p) + " DONE!", "**" + c.title() + "**", GOLD);
        p.sendSystemMessage(Emphasis.CHAT.of("**Chapter done: " + c.title() + "!** {+You got " + Money.format(c.coins()) + ", " + c.guild() + " Guild points and a satchel.}"));
        if (chapter(p) == null) p.sendSystemMessage(Emphasis.CHAT.of(Plot.NEXT));
        String name = p.getGameProfile().name();
        eternia.land.Chronicle.first(p, "story:" + c.id(), "**" + name + "** was the **first** to hear what knocks under Veyr.", "first heard what knocks under Veyr");
    }
    /** What to do now, with a button that lights the way. */
    private static void goal(ServerPlayer p) {
        var s = step(p); if (s == null) return;
        p.sendSystemMessage(Emphasis.CHAT.of("**Story:** ").append(Emphasis.CHAT.of(s.goal())).append(" ")
            .append(Component.literal("[SHOW ME THE WAY]").withStyle(x -> x.withBold(true).withColor(0x6fe08a).withClickEvent(new ClickEvent.RunCommand("/story")))));
    }
    private static void more(ServerPlayer p, Plot.Step s, String what) {
        int n = count(p);
        if (n >= s.count()) finish(p, s.id(), ""); else p.sendOverlayMessage(Emphasis.CHAT.of("**" + n + " of " + s.count() + "** " + what));
    }

    // ---- every tick ----

    private static void tick(ServerPlayer p) {
        if (!p.hasData(DATA) && p.tickCount % 40 != 0 || p.isSpectator() || !p.isAlive()) return;
        if (watching(p)) { scene(p); return; }
        var s = step(p);
        if (s == null) {
            if (p.tickCount % 40 == 0 && p.tickCount > SETTLED && !eternia.dev.Mock.is(p) && !Boolean.getBoolean("eternia.smoke") && chapter(p) != null && !eternia.creation.Creation.pending(p) && inVeyr(p)) begin(p);
            return;
        }
        var l = p.level();
        switch (s.kind()) {
            case "trail" -> { if (p.tickCount % 10 == 0 && here(p)) {
                var spots = trail(l, s);
                for (int i = 0; i < spots.size(); i++) {
                    if ((data(p).getIntOr("mask", 0) >> i & 1) > 0) continue;
                    var at = Vec3.atBottomCenterOf(spots.get(i));
                    double d = at.distanceToSqr(p.position());
                    if (d < SPOT * SPOT) {
                        int bit = 1 << i;
                        save(p, t -> t.putInt("mask", t.getIntOr("mask", 0) | bit));
                        sound(p, SoundEvents.GLASS_BREAK, .6f, 1.5f);
                        l.sendParticles(p, ParticleTypes.SNOWFLAKE, true, true, at.x, at.y + .3, at.z, 40, .6, .3, .6, .08);
                        more(p, s, "cold spots found");
                        return;
                    }
                    if (d < 64 * 64) { l.sendParticles(p, ParticleTypes.SNOWFLAKE, true, true, at.x, at.y + .2, at.z, 14, .8, .1, .8, .01); l.sendParticles(p, ParticleTypes.END_ROD, true, true, at.x, at.y + 1.4, at.z, 3, .1, .8, .1, 0); }
                }
            } }
            case "go" -> { if (p.tickCount % 10 == 0 && near(p, s, DOOR)) finish(p, s.id(), ""); }
            case "knock" -> {
                boolean down = p.isShiftKeyDown(), was = Boolean.TRUE.equals(DOWN.put(p.getUUID(), down));
                if (down && !was && near(p, s, DOOR)) {
                    save(p, t -> t.putInt("n", t.getIntOr("n", 0) + 1));
                    sound(p, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, .5f, 1.2f);
                    more(p, s, "knocks");
                }
            }
            default -> { }
        }
    }
    private static void scene(ServerPlayer p) {
        var s = step(p); long now = p.level().getGameTime();
        int at = data(p).getIntOr("beat", 1) - 1;
        if (s == null || at >= s.scene().size()) { advance(p); return; }
        if (now < BEATS.computeIfAbsent(p.getUUID(), x -> now + 40)) return;
        var b = s.scene().get(at);
        if (!b.sound().isEmpty()) switch (b.sound()) {
            case "knock" -> sound(p, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, .9f, .5f);
            default -> sound(p, SoundEvents.WARDEN_AMBIENT, .4f, .5f);
        }
        if (!b.say().isEmpty()) p.sendSystemMessage(Component.empty().withStyle(x -> x.withItalic(true).withColor(0xd8d0c0)).append(Emphasis.CHAT.of(b.say())));
        if (!b.voice().isEmpty()) {
            p.sendSystemMessage(Component.literal("Somewhere below: ").withStyle(x -> x.withBold(true).withColor(0xff8a4b)).append(Component.literal("\"" + b.voice().replace("{you}", p.getGameProfile().name()) + "\"").withStyle(x -> x.withBold(false).withColor(0xffc9a0))));
            sound(p, SoundEvents.FIRE_AMBIENT, .8f, .6f);
        }
        if (at + 1 >= s.scene().size()) { BEATS.remove(p.getUUID()); advance(p); return; }
        save(p, t -> t.putInt("beat", at + 2));
        BEATS.put(p.getUUID(), now + s.scene().get(at + 1).after());
    }
    private static void sound(ServerPlayer p, Holder<SoundEvent> s, float volume, float pitch) {
        if (p.connection != null) p.connection.send(new ClientboundSoundPacket(s, SoundSource.PLAYERS, p.getX(), p.getY(), p.getZ(), volume, pitch, p.getRandom().nextLong()));
    }
    private static void sound(ServerPlayer p, SoundEvent s, float volume, float pitch) { sound(p, BuiltInRegistries.SOUND_EVENT.wrapAsHolder(s), volume, pitch); }

    // ---- places ----

    private static boolean here(ServerPlayer p) { return stage != null || p.level().dimension() == Level.OVERWORLD && Capital.ready(p.level()) && Capital.modern(p.level()); }
    private static boolean inVeyr(ServerPlayer p) { return here(p) && (stage != null || Capital.zone(p.level(), p.blockPosition()) && Math.abs(p.getX()) < 160 && Math.abs(p.getZ()) < 160); }
    private static BlockPos spot(ServerLevel l, String what) {
        if (stage != null) return stage.apply(what);
        return switch (what) { case "door" -> Capital.quietDoor(l); case "garden" -> Citizens.spot(l, "to_willa"); default -> Citizens.spot(l, what); };
    }
    private static boolean near(ServerPlayer p, Plot.Step s, double far) {
        if (!here(p)) return false;
        var at = spot(p.level(), s.at());
        return at != null && Math.abs(p.getY() - at.getY()) < 4 && at.distToCenterSqr(p.getX(), at.getY() + .5, p.getZ()) < far * far;
    }
    /** The cold spots between two places, spread evenly along the streets. */
    static List<BlockPos> trail(ServerLevel l, Plot.Step s) {
        if (stage != null) return java.util.stream.IntStream.range(0, s.count()).mapToObj(i -> stage.apply("spot" + i)).toList();
        var old = TRAILS.get(s.id()); if (old != null && old.getFirst().getY() == Citizens.floor(l)) return old.subList(1, old.size());
        var from = spot(l, s.from()); var to = spot(l, s.to());
        var way = new ArrayList<BlockPos>(); way.add(from);
        var via = s.via().isEmpty() ? from : spot(l, s.via());
        if (via != from) way.addAll(Citizens.walk(l, from, via));
        way.addAll(Citizens.walk(l, via, to));
        // Under the open sky and where the street really is: not through a wall, on a stall or in somebody's kitchen.
        var open = new ArrayList<BlockPos>(); var any = new ArrayList<BlockPos>();
        boolean known = true;
        for (int i = 1; i < way.size(); i++) {
            var a = Vec3.atBottomCenterOf(way.get(i - 1)); var b = Vec3.atBottomCenterOf(way.get(i));
            for (double d = 0, far = a.distanceTo(b); d < far; d++) {
                var q = BlockPos.containing(a.lerp(b, d / far)); any.add(q);
                if (!l.hasChunkAt(q)) { known = false; continue; }
                var stand = Citizens.near(l, q.getX(), q.getZ());
                if (Math.max(Math.abs(stand.getX() - q.getX()), Math.abs(stand.getZ() - q.getZ())) < 2 && l.canSeeSky(stand)) open.add(stand);
            }
        }
        var line = known && open.size() >= s.count() * 4 ? open : any;
        var out = new ArrayList<BlockPos>();
        out.add(new BlockPos(0, Citizens.floor(l), 0));   // whose Veyr this is: a client can open another world
        for (int n = 1; n <= s.count(); n++) out.add(line.get((int) ((line.size() - 1) * (n - .5) / s.count())));
        if (known) TRAILS.put(s.id(), out);
        return out.subList(1, out.size());
    }
    /** Where the player has to go now, or null: nowhere, or not in this world. */
    public static BlockPos place(ServerPlayer p) {
        var s = now(p); if (s == null || !here(p)) return null;
        var l = p.level();
        return switch (s.kind()) {
            case "talk" -> stage != null ? stage.apply(s.to()) : Citizens.whereabouts(l, s.to());
            case "trail" -> { var spots = trail(l, s); for (int i = 0; i < spots.size(); i++) if ((data(p).getIntOr("mask", 0) >> i & 1) == 0) yield spots.get(i); yield null; }
            default -> spot(l, s.at());
        };
    }
    /** The points on the way there, down or up the library stairs where it needs them. */
    private static List<BlockPos> path(ServerPlayer p, BlockPos to) {
        var l = p.level();
        if (stage != null) return List.of(to);
        int under = Citizens.floor(l) - 3; var stairs = Capital.archiveStairs(l);
        boolean below = p.getY() < under, down = to.getY() < under;
        if (below && down) return List.of(to);
        var out = new ArrayList<BlockPos>();
        if (below) { out.addAll(stairs.reversed()); out.addAll(Citizens.walk(l, stairs.getFirst(), to)); }
        else if (down) { out.addAll(Citizens.walk(l, p.blockPosition(), stairs.getFirst())); out.addAll(stairs.subList(1, stairs.size())); out.add(to); }
        else out.addAll(Citizens.walk(l, p.blockPosition(), to));
        return out;
    }
    /** Lights the way and says what to do. */
    public static void way(ServerPlayer p) {
        if (chapter(p) == null) { p.sendSystemMessage(Emphasis.CHAT.of(Plot.NEXT)); return; }
        if (watching(p)) { p.sendSystemMessage(Emphasis.CHAT.of("**Wait.** Listen.")); return; }
        if (stage == null && !Capital.modern(p.level())) { p.sendSystemMessage(Emphasis.CHAT.of("The story happens in the city of **Veyr**. {-This world doesn't have it.}")); return; }
        if (!inVeyr(p)) { p.sendSystemMessage(Emphasis.CHAT.of((step(p) == null ? "Your story starts in **Veyr**. " : step(p).goal() + " ") + veyr(p))); return; }
        if (!begun(p)) { begin(p); return; }
        var to = place(p);
        if (to == null) { goal(p); return; }
        StoryTalk.light(p, path(p, to));
        var s = step(p); int n = count(p);
        p.sendSystemMessage(Emphasis.CHAT.of("**Story:** " + s.goal() + (s.count() > 0 && n > 0 ? " (" + n + " of " + s.count() + ")" : "")
            + (to.closerToCenterThan(p.position(), 7) ? " {+It's right here.}" : " {+Follow the lights:} **" + (int) Math.sqrt(p.blockPosition().distSqr(to)) + " blocks**.")));
    }
    /** How far Veyr is from here. */
    static String veyr(ServerPlayer p) {
        if (p.level().dimension() != Level.OVERWORLD) return "Veyr is **in another world**. Go back to the Overworld.";
        int far = (int) Math.hypot(p.getX(), p.getZ());
        return "Veyr is **" + far + " blocks " + StoryTalk.side(-p.getX(), -p.getZ()) + "** of here, at **X 0, Z 0**.";
    }

    // ---- fights ----

    /** Keeps a few creatures at every place where somebody is on a fight, and sends the others away. */
    private static void fights(ServerLevel l) {
        var at = new HashMap<Plot.Step, List<ServerPlayer>>();
        for (var p : l.players()) { var s = now(p); if (s != null && s.kind().equals("fight") && p.isAlive() && !p.isSpectator() && here(p)) at.computeIfAbsent(s, k -> new ArrayList<>()).add(p); }
        for (var e : at.entrySet()) {
            var s = e.getKey(); var centre = spot(l, s.at()); if (centre == null) continue;
            var here = e.getValue().stream().filter(p -> near(p, s, FIGHT)).toList();
            if (here.isEmpty()) continue;
            if (l.getDifficulty() == Difficulty.PEACEFUL) {   // nothing can live there: it melts by itself
                for (var p : here) { save(p, t -> t.putInt("n", t.getIntOr("n", 0) + 1)); more(p, s, "gone"); }
                continue;
            }
            int left = here.stream().mapToInt(p -> s.count() - count(p)).max().orElse(0), alive = foes(l, centre, s.id()).size();
            if (alive < Math.min(AT_ONCE, left)) send(l, s, centre, here.get(l.getRandom().nextInt(here.size())));
        }
        for (var p : l.players()) if (p.tickCount % 100 < 20) for (var f : l.getEntitiesOfClass(Mob.class, new AABB(p.blockPosition()).inflate(96), m -> m.entityTags().contains(FOE)))
            if (at.entrySet().stream().noneMatch(e -> f.entityTags().contains(tag(e.getKey().id())) && e.getValue().stream().anyMatch(q -> q.distanceToSqr(f) < GONE * GONE))) { l.sendParticles(ParticleTypes.POOF, f.getX(), f.getY() + .4, f.getZ(), 8, .3, .3, .3, 0); f.discard(); }
    }
    private static String tag(String step) { return FOE + "_" + step; }
    public static List<Mob> foes(ServerLevel l, BlockPos at, String step) { return l.getEntitiesOfClass(Mob.class, new AABB(at).inflate(GONE), m -> m.isAlive() && m.entityTags().contains(tag(step))); }
    private static void send(ServerLevel l, Plot.Step s, BlockPos centre, ServerPlayer at) {
        if (!(Creatures.BEASTS.get(s.foe()).get().create(l, EntitySpawnReason.EVENT) instanceof Mob m)) return;
        m.addTag(FOE); m.addTag(tag(s.id()));
        var r = l.getRandom();
        for (int i = 0; i < 30; i++) {
            if (!fits(l, m, centre, r.nextInt(11) - 5, r.nextInt(11) - 5) || m.distanceToSqr(at) < 4) continue;
            m.setYRot(r.nextFloat() * 360);
            m.setPersistenceRequired();
            l.addFreshEntity(m);
            m.setTarget(at);
            l.sendParticles(s.foe().equals("rime_bud") ? ParticleTypes.SNOWFLAKE : ParticleTypes.LAVA, m.getX(), m.getY() + .3, m.getZ(), 12, .3, .2, .3, .05);
            return;
        }
        m.discard();
    }
    /** Puts a creature on solid ground this far from the middle of a fight, if there is room. */
    private static boolean fits(ServerLevel l, Mob m, BlockPos centre, int dx, int dz) {
        for (int dy = 1; dy >= -2; dy--) {
            var q = centre.offset(dx, dy, dz);
            m.snapTo(q.getX() + .5, q.getY(), q.getZ() + .5, 0, 0);
            if (l.getBlockState(q.below()).isFaceSturdy(l, q.below(), net.minecraft.core.Direction.UP) && l.getFluidState(q).isEmpty() && l.noCollision(m)) return true;
        }
        return false;
    }
    /** For the check of a real Veyr: every place of the story is there, can be stood on and has room for its fight. */
    public static String layout(ServerLevel l) {
        var out = new StringBuilder("story places OK:");
        for (var c : Plot.CHAPTERS) for (var s : c.steps()) {
            var all = s.kind().equals("talk") ? List.of(Citizens.spot(l, "to_" + s.to())) : s.kind().equals("trail") ? trail(l, s) : List.of(spot(l, s.at()));
            for (int i = 0; i < all.size(); i++) {
                var q = all.get(i);
                if (Citizens.near(l, q.getX(), q.getZ()) == null || !l.getBlockState(q).getCollisionShape(l, q).isEmpty() || !l.getBlockState(q.above()).getCollisionShape(l, q.above()).isEmpty() || l.getBlockState(q.below()).getCollisionShape(l, q.below()).isEmpty())
                    throw new IllegalStateException("story: nobody can stand at " + q + " for " + s.id() + ": " + l.getBlockState(q.below()) + ", " + l.getBlockState(q) + ", " + l.getBlockState(q.above()));
                if (i > 0 && q.distSqr(all.get(i - 1)) < 36) throw new IllegalStateException("story: cold spots at " + all.get(i - 1) + " and " + q + " are too close");
            }
            out.append(' ').append(s.id()).append(all.stream().map(q -> "(" + q.toShortString().replace(" ", "") + ")").toList());
            if (!s.kind().equals("fight")) continue;
            var m = (Mob) Creatures.BEASTS.get(s.foe()).get().create(l, EntitySpawnReason.EVENT); int room = 0;
            for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) if (fits(l, m, all.getFirst(), x, z)) room++;
            m.discard();
            if (room < 20) throw new IllegalStateException("story: room for " + room + " creatures at " + all.getFirst() + " for " + s.id());
            out.append(" room ").append(room);
        }
        return out.toString();
    }
    private static void beaten(ServerLevel l, LivingEntity foe) {
        for (var p : List.copyOf(l.players())) {
            var s = now(p);
            if (s == null || !s.kind().equals("fight") || !foe.entityTags().contains(tag(s.id())) || p.distanceToSqr(foe) > CREDIT * CREDIT) continue;
            save(p, t -> t.putInt("n", t.getIntOr("n", 0) + 1));
            more(p, s, "beaten");
        }
    }

    // ---- commands ----

    private static void commands(RegisterCommandsEvent e) {
        var admin = Commands.literal("admin").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        admin.then(Commands.literal("next").executes(c -> next(c.getSource(), c.getSource().getPlayerOrException())).then(Commands.argument("player", EntityArgument.player()).executes(c -> next(c.getSource(), EntityArgument.getPlayer(c, "player")))));
        admin.then(Commands.literal("reset").executes(c -> reset(c.getSource(), c.getSource().getPlayerOrException())).then(Commands.argument("player", EntityArgument.player()).executes(c -> reset(c.getSource(), EntityArgument.getPlayer(c, "player")))));
        e.getDispatcher().register(Commands.literal("story").executes(c -> { way(c.getSource().getPlayerOrException()); return 1; }).then(admin));
    }
    private static int next(CommandSourceStack from, ServerPlayer p) {
        String name = p.getGameProfile().name();
        if (chapter(p) == null) { from.sendFailure(Component.literal(name + " has finished every chapter.")); return 0; }
        if (!begun(p)) begin(p);
        else if (watching(p)) { BEATS.remove(p.getUUID()); advance(p); }
        else { var s = step(p); finish(p, s.id(), s.choices().isEmpty() ? "" : s.choices().getFirst().id()); }
        var s = step(p);
        from.sendSuccess(() -> Component.literal("Story of " + name + ": " + (s == null ? "chapter done" : "step " + (stepNumber(p) + 1) + " of " + chapter(p).steps().size() + ", " + s.id() + (watching(p) ? ", scene playing" : ""))), true);
        return 1;
    }
    private static int reset(CommandSourceStack from, ServerPlayer p) {
        forget(p); begin(p);
        from.sendSuccess(() -> Component.literal("The story of " + p.getGameProfile().name() + " starts over."), true);
        return 1;
    }
}
