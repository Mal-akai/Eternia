package eternia.story;

import eternia.text.Voice;
import eternia.city.Capital;
import eternia.city.Citizens;
import eternia.city.town.Town;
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
 * The stories: the first one, which shows every new player around, and side stories. Everyone goes at their own pace. What happens is written in {@link Plot}; this
 * keeps where a player is, sees a step being done, sends the creatures that belong to it and shows the way to what is next.
 * Players on the same step help each other: a beaten creature counts for all of them nearby.
 */
public final class Story {
    private Story() {}
    /** On creatures of the story: they may enter the city and fight there, and they never stay. */
    public static final String FOE = "eternia_story";
    private static final int GOLD = 0xffce71, AT_ONCE = 4;
    /** A new player gets this long to look around before the story finds them (ticks). */
    private static final int SETTLED = 400;
    /** How near a fight's place creatures appear, how near to a beaten one counts, and where the last player on the step is too far. */
    private static final double FIGHT = 16, CREDIT = 24, GONE = 40, SPOT = 2.5, DOOR = 5;

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "eternia");
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("eternia");
    /** Per story "chapter" and "step" by number, "begun", "n" and "mask" (how far the step is), "beat" (from 1, in a scene), "picks" (answers by step); and "focus". */
    private static final Supplier<AttachmentType<CompoundTag>> DATA = ATTACHMENTS.register("story",
        () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC.fieldOf("story")).copyOnDeath().sync((holder, to) -> holder == to, ByteBufCodecs.COMPOUND_TAG).build());
    public static final DeferredItem<Item> LIGHT = ITEMS.registerItem("homelight", Homelight::new, () -> new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant());

    /** Client to server: show me the way of this story. */
    public record Way(String tale) implements CustomPacketPayload {
        public static final Type<Way> TYPE = new Type<>(Identifier.fromNamespaceAndPath("eternia", "story_way"));
        static final StreamCodec<io.netty.buffer.ByteBuf, Way> CODEC = ByteBufCodecs.stringUtf8(64).map(Way::new, Way::tale);
        @Override public Type<Way> type() { return TYPE; }
    }

    /** When the next moment of a scene comes, and who held sneak a tick ago. */
    private static final Map<String, Long> BEATS = new HashMap<>();
    private static String key(Player p, Plot.Tale tale) { return p.getUUID() + tale.id(); }
    /** When a player whose first story hasn't begun was first seen in the city, by their own ticks. */
    private static final Map<UUID, Integer> ARRIVED = new HashMap<>();
    private static final Map<UUID, Boolean> DOWN = new HashMap<>();
    private static final Map<String, List<BlockPos>> TRAILS = new HashMap<>();
    /** Launch test only: where things are, in a world without Veyr. */
    public static Function<String, BlockPos> stage;
    /** Launch test only: what a few seconds of play do, without waiting for a scene. */
    public static void pass(ServerPlayer p) { p.tickCount = 0; for (var t : Plot.TALES) BEATS.replace(key(p, t), 0L); tick(p); fights(p.level()); }

    public static void register(IEventBus bus) {
        ATTACHMENTS.register(bus);
        ITEMS.register(bus);
        bus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1").playToServer(Way.TYPE, Way.CODEC, (m, c) -> { if (c.player() instanceof ServerPlayer p) for (var t : Plot.TALES) if (t.id().equals(m.tale())) { if (begun(p, t)) focus(p, t); way(p, t); } }));
        var game = NeoForge.EVENT_BUS;
        game.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p) tick(p); });
        game.addListener((ServerTickEvent.Post e) -> { if (e.getServer().getTickCount() % 20 == 0) fights(e.getServer().overworld()); });
        game.addListener(net.neoforged.bus.api.EventPriority.LOWEST, (LivingDeathEvent e) -> { if (e.getEntity().entityTags().contains(FOE) && e.getEntity().level() instanceof ServerLevel l) beaten(l, e.getEntity()); });
        game.addListener((EntityJoinLevelEvent e) -> { if (e.loadedFromDisk() && e.getEntity().entityTags().contains(FOE)) e.setCanceled(true); });
        game.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { for (var t : Plot.TALES) BEATS.remove(key(e.getEntity(), t)); DOWN.remove(e.getEntity().getUUID()); ARRIVED.remove(e.getEntity().getUUID()); });
        game.addListener(Story::commands);
        TestMenu.add("World", "Story: next step", "Finishes the step you are on, with everything it gives.", "story admin next", TestMenu.CLOSE);
        TestMenu.add("World", "Story: start over", "Forgets every story, and starts the first one.", "story admin reset", TestMenu.CLOSE);
        for (var t : Plot.TALES) if (t.side()) TestMenu.add("World", "Side story: " + t.chapters().getFirst().title(), "In " + Town.called(t.chapters().getFirst().city()) + ". Starts it over.", "story admin side " + t.id(), TestMenu.CLOSE);
    }

    // ---- where a player is. Works on both sides; a client only knows its own ----

    private static CompoundTag data(Player p, Plot.Tale tale) { return p.getData(DATA).getCompoundOrEmpty(tale.id()); }
    public static int chapterNumber(Player p, Plot.Tale tale) { return data(p, tale).getIntOr("chapter", 0); }
    /** The chapter a player is in or can begin, or null after the last one. */
    public static Plot.Chapter chapter(Player p, Plot.Tale tale) { int c = chapterNumber(p, tale); return c < tale.chapters().size() ? tale.chapters().get(c) : null; }
    /** Whether a player has done anything of this chapter. A side story can be taken up without it. */
    public static boolean begun(Player p, Plot.Tale tale) { return data(p, tale).getBooleanOr("begun", false); }
    public static int stepNumber(Player p, Plot.Tale tale) { return data(p, tale).getIntOr("step", 0); }
    /** The step a player is on, or null outside a chapter. */
    public static Plot.Step step(Player p, Plot.Tale tale) { var c = chapter(p, tale); int s = stepNumber(p, tale); return c != null && (tale.side() || begun(p, tale)) && s < c.steps().size() ? c.steps().get(s) : null; }
    /** The step is done and its scene is playing. */
    public static boolean watching(Player p, Plot.Tale tale) { return data(p, tale).getIntOr("beat", 0) > 0; }
    /** What a player can do something about just now, or null. */
    private static Plot.Step now(Player p, Plot.Tale tale) { return watching(p, tale) ? null : step(p, tale); }
    /** How much of the step is done. */
    public static int count(Player p, Plot.Tale tale) { var s = step(p, tale); return s == null ? 0 : s.kind().equals("trail") ? Integer.bitCount(data(p, tale).getIntOr("mask", 0)) : data(p, tale).getIntOr("n", 0); }
    public static String pick(Player p, Plot.Tale tale, String step) { return data(p, tale).getCompoundOrEmpty("picks").getStringOr(step, ""); }
    /** The story that waits at this person of a city, by their id, the main one first; or null. */
    public static Plot.Tale waits(Player p, String who) {
        for (var t : Plot.TALES) { var s = now(p, t); if (s != null && s.kind().equals("talk") && s.to().equals(who)) return t; }
        return null;
    }
    /** Everyone a story waits at, by their ids. */
    public static List<String> targets(Player p) { return Plot.TALES.stream().map(t -> now(p, t)).filter(s -> s != null && s.kind().equals("talk")).map(Plot.Step::to).toList(); }
    /** What is done, including the step whose scene is playing. */
    public static boolean done(Player p, Plot.Tale tale, String step) {
        int c = chapterNumber(p, tale);
        for (int i = 0; i < tale.chapters().size() && i <= c; i++) { var steps = tale.chapters().get(i).steps(); for (int k = 0; k < steps.size(); k++) if (steps.get(k).id().equals(step)) return i < c || k < stepNumber(p, tale) || k == stepNumber(p, tale) && watching(p, tale); }
        return false;
    }
    /** The story the lights lead along: the one last taken up, as long as it goes on. */
    public static Plot.Tale focus(Player p) {
        String id = p.getData(DATA).getStringOr("focus", "");
        for (var t : Plot.TALES) if (t.id().equals(id) && begun(p, t)) return t;
        return Plot.MAIN;
    }
    private static void focus(ServerPlayer p, Plot.Tale tale) { if (focus(p) == tale) return; var t = p.getData(DATA).copy(); t.putString("focus", tale.id()); p.setData(DATA, t); }
    /** Something this person says because of what the player did, or null. */
    public static String echo(ServerPlayer p, String who) {
        var fit = Plot.ECHOES.getOrDefault(who, List.of()).stream().filter(e -> Plot.TALES.stream().anyMatch(t -> done(p, t, e.after()) && (e.pick().isEmpty() || e.pick().equals(pick(p, t, e.after()))))).toList();
        return fit.isEmpty() ? null : fit.get(p.getRandom().nextInt(fit.size())).say();
    }
    private static void save(ServerPlayer p, Plot.Tale tale, java.util.function.Consumer<CompoundTag> change) { var all = p.getData(DATA).copy(); var t = all.getCompoundOrEmpty(tale.id()).copy(); change.accept(t); all.put(tale.id(), t); p.setData(DATA, all); }
    public static void forget(ServerPlayer p) { p.removeData(DATA); for (var t : Plot.TALES) BEATS.remove(key(p, t)); DOWN.remove(p.getUUID()); }
    public static final DeferredItem<Item> LOAF = ITEMS.registerItem("barrow_loaf", BarrowLoaf::new, () -> new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON).food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(10).saturationModifier(.9f).build()));
    public static boolean holdsLight(Player p) { return p.getMainHandItem().is(LIGHT.get()) || p.getOffhandItem().is(LIGHT.get()); }
    /** How long the flame of this player's Homelight still rests (ticks). It rests with the player, so a second lantern is no second way home. */
    static long rests(ServerPlayer p) { return Math.max(0, p.getData(DATA).getLongOr("rests", 0) - p.level().getServer().overworld().getGameTime()); }
    static void rest(ServerPlayer p, int ticks) { var t = p.getData(DATA).copy(); t.putLong("rests", p.level().getServer().overworld().getGameTime() + ticks); p.setData(DATA, t); }
    /** Whether this player earned a Homelight and has none with them. Whoever put it together makes them another. */
    public static boolean lostLight(ServerPlayer p, String who) {
        var last = Plot.MAIN.chapters().getLast().steps().getLast();
        return last.to().equals(who) && done(p, Plot.MAIN, last.id()) && !p.getInventory().hasAnyMatching(s -> s.is(LIGHT.get()));
    }
    public static void newLight(ServerPlayer p) { Rewards.give(p, new ItemStack(LIGHT.get())); }

    // ---- a step is done ----

    /** Begins the chapter that waits for this player. */
    static void begin(ServerPlayer p, Plot.Tale tale) {
        var c = chapter(p, tale); if (c == null || begun(p, tale)) return;
        save(p, tale, t -> t.putBoolean("begun", true));
        Fun.cheer(p, c.title().toUpperCase(java.util.Locale.ROOT), c.about(), GOLD);
        Voice.STORY.say(c.title(), c.about()).from("Your first story").to(p);
        sound(p, SoundEvents.BELL_BLOCK, .6f, .7f);
        goal(p, tale);
    }
    /** Finishes the step of this name, if the player is on it. {@code pick} is their answer, or "". */
    public static void finish(ServerPlayer p, Plot.Tale tale, String id, String pick) {
        var s = now(p, tale); if (s == null || !s.id().equals(id)) return;
        if (!begun(p, tale)) {   // a side story begins with the first word about it
            var c = chapter(p, tale);
            Fun.cheer(p, c.title().toUpperCase(java.util.Locale.ROOT), c.about(), GOLD);
            Voice.STORY.say(c.title(), c.about()).from("A side story").to(p);
        }
        save(p, tale, t -> {
            t.putBoolean("begun", true); t.remove("n"); t.remove("mask");
            if (!pick.isEmpty()) { var picks = t.getCompoundOrEmpty("picks").copy(); picks.putString(id, pick); t.put("picks", picks); }
            if (!s.scene().isEmpty()) t.putInt("beat", 1);
        });
        focus(p, tale);
        if (!s.gives().isEmpty()) Rewards.give(p, new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(s.gives()))));
        sound(p, SoundEvents.EXPERIENCE_ORB_PICKUP, .5f, 1.4f);
        if (s.scene().isEmpty()) advance(p, tale); else BEATS.put(key(p, tale), p.level().getGameTime() + s.scene().getFirst().after());
    }
    /** For somebody who knows all this: the first story counts as told, with what it gives and without its words. */
    public static void skip(ServerPlayer p) {
        var c = chapter(p, Plot.MAIN); if (c == null) return;
        save(p, Plot.MAIN, t -> { for (String k : List.copyOf(t.keySet())) t.remove(k); t.putInt("chapter", Plot.MAIN.chapters().size()); });
        BEATS.remove(key(p, Plot.MAIN));
        Money.reward(p, c.coins()); Bounties.esteem(p, c.guild()); Rewards.give(p, Rewards.satchel(Rewards.Tier.valueOf(c.satchel()))); newLight(p);
    }
    private static void advance(ServerPlayer p, Plot.Tale tale) {
        var c = chapter(p, tale); if (c == null) return;
        boolean last = stepNumber(p, tale) + 1 >= c.steps().size();
        save(p, tale, t -> {
            t.remove("beat");
            if (last) { t.putInt("chapter", t.getIntOr("chapter", 0) + 1); t.putInt("step", 0); t.remove("begun"); }
            else t.putInt("step", t.getIntOr("step", 0) + 1);
        });
        if (!last) { goal(p, tale); return; }
        Money.reward(p, c.coins());
        Bounties.esteem(p, c.guild());
        Rewards.give(p, Rewards.satchel(Rewards.Tier.valueOf(c.satchel())));
        Fun.cheer(p, tale.side() ? "STORY DONE!" : "YOU ARE READY!", tale.side() ? "**" + c.title() + "**" : "{+The world is yours.}", GOLD);
        Voice.STORY.say(c.title(), "{+You got " + Money.format(c.coins()) + ", " + c.guild() + " Guild points and a satchel.}").from("The story is told").to(p);
        if (!tale.side() && chapter(p, tale) == null) Voice.STORY.say("", Plot.NEXT).to(p);
        String name = p.getGameProfile().name();
        eternia.land.Chronicle.first(p, "story:" + c.id(), "**" + name + "** was the **first** to " + c.deed() + ".", c.brief());
    }
    /** What to do now, with a button that lights the way. */
    private static void goal(ServerPlayer p, Plot.Tale tale) {
        var s = step(p, tale); if (s == null) return;
        var say = Voice.STORY.say("", s.goal());
        (s.kind().equals("do") && s.at().isEmpty() ? say : say.button("SHOW ME THE WAY", "/story")).to(p);
    }
    private static void more(ServerPlayer p, Plot.Tale tale, Plot.Step s, String what) {
        int n = count(p, tale);
        if (n >= s.count()) finish(p, tale, s.id(), ""); else p.sendOverlayMessage(Emphasis.CHAT.of("**" + n + " of " + s.count() + "** " + what));
    }

    // ---- every tick ----

    private static void tick(ServerPlayer p) {
        if (!p.hasData(DATA) && p.tickCount % 40 != 0 || p.isSpectator() || !p.isAlive()) return;
        for (var t : Plot.TALES) tick(p, t);
    }
    private static void tick(ServerPlayer p, Plot.Tale tale) {
        if (watching(p, tale)) { scene(p, tale); return; }
        var s = step(p, tale);
        var c = chapter(p, tale);
        if (s == null) {
            if (!tale.side() && p.tickCount % 40 == 0 && !eternia.dev.Mock.is(p) && !Boolean.getBoolean("eternia.smoke") && c != null && !eternia.creation.Creation.pending(p) && inside(p, c.city())
                && p.tickCount - ARRIVED.merge(p.getUUID(), p.tickCount, Math::min) > SETTLED) begin(p, tale);
            return;
        }
        var l = p.level();
        switch (s.kind()) {
            case "trail" -> { if (p.tickCount % 10 == 0 && here(p, c.city())) {
                var spots = trail(l, c.city(), s); boolean frost = !s.trace().equals("grain");
                var dust = frost ? ParticleTypes.SNOWFLAKE : new net.minecraft.core.particles.DustParticleOptions(0xe8c052, 1.3f);
                for (int i = 0; i < spots.size(); i++) {
                    if ((data(p, tale).getIntOr("mask", 0) >> i & 1) > 0) continue;
                    var at = Vec3.atBottomCenterOf(spots.get(i));
                    double d = at.distanceToSqr(p.position());
                    if (d < SPOT * SPOT) {
                        int bit = 1 << i;
                        save(p, tale, t -> t.putInt("mask", t.getIntOr("mask", 0) | bit));
                        sound(p, frost ? SoundEvents.GLASS_BREAK : SoundEvents.CROP_BREAK, .8f, 1.5f);
                        l.sendParticles(p, dust, true, true, at.x, at.y + .3, at.z, 40, .6, .3, .6, .08);
                        more(p, tale, s, frost ? "cold spots found" : "heaps of grain found");
                        return;
                    }
                    if (d < 64 * 64) { l.sendParticles(p, dust, true, true, at.x, at.y + .2, at.z, 14, .8, .1, .8, .01); l.sendParticles(p, ParticleTypes.END_ROD, true, true, at.x, at.y + 1.4, at.z, 3, .1, .8, .1, 0); }
                }
            } }
            case "go" -> { if (p.tickCount % 10 == 0 && near(p, c.city(), s, DOOR)) finish(p, tale, s.id(), ""); }
            case "do" -> { if (p.tickCount % 10 == 0 && eternia.guide.Guide.done(p).contains(s.what())) finish(p, tale, s.id(), ""); }
            case "knock" -> {
                boolean down = p.isShiftKeyDown(), was = Boolean.TRUE.equals(DOWN.put(p.getUUID(), down));
                if (down && !was && near(p, c.city(), s, DOOR)) {
                    save(p, tale, t -> t.putInt("n", t.getIntOr("n", 0) + 1));
                    sound(p, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, .5f, 1.2f);
                    more(p, tale, s, "knocks");
                }
            }
            default -> { }
        }
    }
    private static void scene(ServerPlayer p, Plot.Tale tale) {
        var s = step(p, tale); long now = p.level().getGameTime();
        int at = data(p, tale).getIntOr("beat", 1) - 1;
        if (s == null || at >= s.scene().size()) { advance(p, tale); return; }
        if (now < BEATS.computeIfAbsent(key(p, tale), x -> now + 40)) return;
        var b = s.scene().get(at);
        if (!b.sound().isEmpty()) switch (b.sound()) {
            case "knock" -> sound(p, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, .9f, .5f);
            default -> sound(p, SoundEvents.WARDEN_AMBIENT, .4f, .5f);
        }
        if (!b.say().isEmpty()) Voice.STORY.say("", Component.empty().withStyle(x -> x.withItalic(true)).append(Voice.STORY.ink(b.say()))).from("").to(p);
        if (!b.voice().isEmpty()) {
            Voice.DANGER.say("", "\"" + b.voice().replace("{you}", p.getGameProfile().name()) + "\"").from("Somewhere below").crest("voice").to(p);
            sound(p, SoundEvents.FIRE_AMBIENT, .8f, .6f);
        }
        if (at + 1 >= s.scene().size()) { BEATS.remove(key(p, tale)); advance(p, tale); return; }
        save(p, tale, t -> t.putInt("beat", at + 2));
        BEATS.put(key(p, tale), now + s.scene().get(at + 1).after());
    }
    private static void sound(ServerPlayer p, Holder<SoundEvent> s, float volume, float pitch) {
        if (p.connection != null) p.connection.send(new ClientboundSoundPacket(s, SoundSource.PLAYERS, p.getX(), p.getY(), p.getZ(), volume, pitch, p.getRandom().nextLong()));
    }
    private static void sound(ServerPlayer p, SoundEvent s, float volume, float pitch) { sound(p, BuiltInRegistries.SOUND_EVENT.wrapAsHolder(s), volume, pitch); }

    // ---- places ----

    /** Whether the city of a story stands in this world and the player is in the same one. */
    private static boolean here(ServerPlayer p, String city) { return stage != null || p.level().dimension() == Level.OVERWORLD && stands(p.level(), city); }
    private static boolean stands(ServerLevel l, String city) { var t = Town.of(city); return t != null ? t.ready(l) : Capital.ready(l) && Capital.modern(l); }
    private static boolean inside(ServerPlayer p, String city) {
        if (!here(p, city) || stage != null) return stage != null;
        var t = Town.of(city);
        return t != null ? t.zone(p.level(), p.blockPosition()) : Capital.zone(p.level(), p.blockPosition()) && Math.abs(p.getX()) < 160 && Math.abs(p.getZ()) < 160;
    }
    private static BlockPos spot(ServerLevel l, String city, String what) {
        if (stage != null) return stage.apply(what);
        var t = Town.of(city); if (t != null) return t.spot(l, what);
        return switch (what) { case "door" -> Capital.quietDoor(l); case "garden" -> Citizens.spot(l, "to_willa"); default -> Citizens.spot(l, what); };
    }
    private static List<BlockPos> walk(ServerLevel l, String city, BlockPos from, BlockPos to) { var t = Town.of(city); return t != null ? t.walk(l, from, to) : Citizens.walk(l, from, to); }
    private static boolean near(ServerPlayer p, String city, Plot.Step s, double far) {
        if (!here(p, city)) return false;
        var at = spot(p.level(), city, s.at());
        return at != null && Math.abs(p.getY() - at.getY()) < 4 && at.distToCenterSqr(p.getX(), at.getY() + .5, p.getZ()) < far * far;
    }
    /** Room for a player here, with ground under it. Not half inside a stair, where nobody would see the heap. */
    private static boolean clear(ServerLevel l, BlockPos q) {
        return l.getBlockState(q).getCollisionShape(l, q).isEmpty() && l.getBlockState(q.above()).getCollisionShape(l, q.above()).isEmpty() && !l.getBlockState(q.below()).getCollisionShape(l, q.below()).isEmpty();
    }
    /** The spots of a trail between two places, spread evenly along the streets. */
    static List<BlockPos> trail(ServerLevel l, String city, Plot.Step s) {
        if (stage != null) return java.util.stream.IntStream.range(0, s.count()).mapToObj(i -> stage.apply("spot" + i)).toList();
        var from = spot(l, city, s.from()); var to = spot(l, city, s.to());
        var old = TRAILS.get(s.id()); if (old != null && old.getFirst().equals(from)) return old.subList(1, old.size());   // a client can open another world, where it is elsewhere
        var way = new ArrayList<BlockPos>(); way.add(from);
        var via = s.via().isEmpty() ? from : spot(l, city, s.via());
        if (via != from) way.addAll(walk(l, city, from, via));
        way.addAll(walk(l, city, via, to));
        // Under the open sky and where the street really is: not through a wall, on a stall or in somebody's kitchen.
        var open = new ArrayList<BlockPos>(); var any = new ArrayList<BlockPos>();
        boolean known = true; var town = Town.of(city);
        for (int i = 1; i < way.size(); i++) {
            var a = Vec3.atBottomCenterOf(way.get(i - 1)); var b = Vec3.atBottomCenterOf(way.get(i));
            for (double d = 0, far = a.distanceTo(b); d < far; d++) {
                var q = BlockPos.containing(a.lerp(b, d / far)); any.add(q);
                if (!eternia.world.Loaded.column(l, q)) { known = false; continue; }
                var stand = town != null ? town.near(l, q.getX(), q.getZ()) : Citizens.near(l, q.getX(), q.getZ());
                if (Math.max(Math.abs(stand.getX() - q.getX()), Math.abs(stand.getZ() - q.getZ())) < 2 && l.canSeeSky(stand) && clear(l, stand)) open.add(stand);
            }
        }
        var line = known && open.size() >= s.count() * 4 ? open : any;
        var out = new ArrayList<BlockPos>();
        out.add(from);
        for (int n = 1; n <= s.count(); n++) out.add(line.get((int) ((line.size() - 1) * (n - .5) / s.count())));
        if (known) TRAILS.put(s.id(), out);
        return out.subList(1, out.size());
    }
    /** Where the player has to go now, or null: nowhere, or not in this world. */
    public static BlockPos place(ServerPlayer p, Plot.Tale tale) {
        var s = now(p, tale); var c = chapter(p, tale); if (s == null || !here(p, c.city())) return null;
        var l = p.level(); var t = Town.of(c.city());
        return switch (s.kind()) {
            case "talk" -> stage != null ? stage.apply(s.to()) : t != null ? t.whereabouts(l, s.to()) : Citizens.whereabouts(l, s.to());
            case "trail" -> { var spots = trail(l, c.city(), s); for (int i = 0; i < spots.size(); i++) if ((data(p, tale).getIntOr("mask", 0) >> i & 1) == 0) yield spots.get(i); yield null; }
            default -> s.at().isEmpty() ? null : spot(l, c.city(), s.at());
        };
    }
    /** For the guards: a place of the story the player follows, if it is in this city. */
    public static boolean leads(ServerPlayer p, String city) { var t = focus(p); var c = chapter(p, t); return c != null && c.city().equals(city) && place(p, t) != null; }
    /** The points on the way there, down or up the library stairs where it needs them. */
    private static List<BlockPos> path(ServerPlayer p, String city, BlockPos to) {
        var l = p.level();
        if (stage != null) return List.of(to);
        if (!city.equals("veyr")) return walk(l, city, p.blockPosition(), to);
        int under = Citizens.floor(l) - 3; var stairs = Capital.archiveStairs(l);
        boolean below = p.getY() < under, down = to.getY() < under;
        if (below && down) return List.of(to);
        var out = new ArrayList<BlockPos>();
        if (below) { out.addAll(stairs.reversed()); out.addAll(Citizens.walk(l, stairs.getFirst(), to)); }
        else if (down) { out.addAll(Citizens.walk(l, p.blockPosition(), stairs.getFirst())); out.addAll(stairs.subList(1, stairs.size())); out.add(to); }
        else out.addAll(Citizens.walk(l, p.blockPosition(), to));
        return out;
    }
    /** Lights the way of the story last taken up. */
    public static void way(ServerPlayer p) { way(p, focus(p)); }
    /** Lights the way and says what to do. */
    public static void way(ServerPlayer p, Plot.Tale tale) {
        var c = chapter(p, tale);
        if (c == null) {
            Voice.STORY.say("", tale.side() ? "You know how this one ends." : Plot.NEXT).to(p);
            for (var t : Plot.TALES) if (t.side() && chapter(p, t) != null) { var x = chapter(p, t); Voice.STORY.say("Somebody else has a story", x.steps().getFirst().goal() + " " + road(p, x.city())).to(p); }
            return;
        }
        if (watching(p, tale)) { Voice.STORY.say("Wait. Listen", "").to(p); return; }
        if (stage == null && !stands(p.level().getServer().overworld(), c.city())) { Voice.STORY.say("A story for another day", "It happens in **" + Town.called(c.city()) + "**, and {-that city doesn't stand in this world yet.}").to(p); return; }
        var s = step(p, tale);
        if (!inside(p, c.city())) { Voice.STORY.say("", (s == null ? "Your first story starts in **" + Town.called(c.city()) + "**. " : s.goal() + " ") + road(p, c.city())).to(p); return; }
        if (s == null) { begin(p, tale); return; }
        var to = place(p, tale);
        if (to == null) { goal(p, tale); return; }
        StoryTalk.light(p, path(p, c.city(), to));
        int n = count(p, tale);
        Voice.STORY.say("", s.goal() + (s.count() > 0 && n > 0 ? " (" + n + " of " + s.count() + ")" : "")
            + (to.closerToCenterThan(p.position(), 7) ? " {+It's right here.}" : " {+Follow the lights:} **" + (int) Math.sqrt(p.blockPosition().distSqr(to)) + " blocks**.")).to(p);
    }
    /** How far the city of a story is from here, and how to travel there. */
    private static String road(ServerPlayer p, String city) {
        var t = Town.of(city); if (t == null) return veyr(p);
        var l = p.level().getServer().overworld();
        if (!t.ready(l)) return "The city of **" + Town.called(city) + "** isn't built yet.";
        if (p.level() != l) return "**" + Town.called(city) + "** is **in another world**. Go back to the Overworld.";
        var at = t.middle(l);
        return "**" + Town.called(city) + "** is **" + (int) Math.hypot(at.getX() - p.getX(), at.getZ() - p.getZ()) + " blocks " + StoryTalk.side(at.getX() - p.getX(), at.getZ() - p.getZ()) + "** of here." + t.way(l);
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
        var fights = new HashMap<Plot.Step, List<ServerPlayer>>();
        for (var t : Plot.TALES) fights.putAll(fights(l, t));
        for (var p : l.players()) if (p.tickCount % 100 < 20) for (var f : l.getEntitiesOfClass(Mob.class, new AABB(p.blockPosition()).inflate(96), m -> m.entityTags().contains(FOE)))
            if (fights.entrySet().stream().noneMatch(e -> f.entityTags().contains(tag(e.getKey().id())) && e.getValue().stream().anyMatch(q -> q.distanceToSqr(f) < GONE * GONE))) { l.sendParticles(ParticleTypes.POOF, f.getX(), f.getY() + .4, f.getZ(), 8, .3, .3, .3, 0); f.discard(); }
    }
    private static Map<Plot.Step, List<ServerPlayer>> fights(ServerLevel l, Plot.Tale tale) {
        var at = new HashMap<Plot.Step, List<ServerPlayer>>();
        for (var p : l.players()) { var s = now(p, tale); if (s != null && s.kind().equals("fight") && p.isAlive() && !p.isSpectator() && here(p, chapter(p, tale).city())) at.computeIfAbsent(s, k -> new ArrayList<>()).add(p); }
        for (var e : at.entrySet()) {
            var s = e.getKey(); String city = chapter(e.getValue().getFirst(), tale).city(); var centre = spot(l, city, s.at()); if (centre == null) continue;
            var here = e.getValue().stream().filter(p -> near(p, city, s, FIGHT)).toList();
            if (here.isEmpty()) continue;
            if (l.getDifficulty() == Difficulty.PEACEFUL) {   // nothing can live there: it melts by itself
                for (var p : here) { save(p, tale, t -> t.putInt("n", t.getIntOr("n", 0) + 1)); more(p, tale, s, "gone"); }
                continue;
            }
            int left = here.stream().mapToInt(p -> s.count() - count(p, tale)).max().orElse(0), alive = foes(l, centre, s.id()).size();
            if (alive < Math.min(AT_ONCE, left)) send(l, s, centre, here.get(l.getRandom().nextInt(here.size())));
        }
        return at;
    }
    private static String tag(String step) { return FOE + "_" + step; }
    public static List<Mob> foes(ServerLevel l, BlockPos at, String step) { return l.getEntitiesOfClass(Mob.class, new AABB(at).inflate(GONE), m -> m.isAlive() && m.entityTags().contains(tag(step))); }
    private static void send(ServerLevel l, Plot.Step s, BlockPos centre, ServerPlayer at) {
        if (!(Creatures.BEASTS.get(s.foe()).get().create(l, EntitySpawnReason.EVENT) instanceof Mob m)) return;
        // No first fight against a Sovereign.
        m.addTag(FOE); m.addTag(tag(s.id())); eternia.progress.Awakened.ordinary(m);
        var r = l.getRandom();
        for (int i = 0; i < 30; i++) {
            if (!fits(l, m, centre, r.nextInt(11) - 5, r.nextInt(11) - 5) || m.distanceToSqr(at) < 4) continue;
            m.setYRot(r.nextFloat() * 360);
            m.setPersistenceRequired();
            l.addFreshEntity(m);
            m.setTarget(at);
            l.sendParticles(switch (s.foe()) { case "rime_bud" -> ParticleTypes.SNOWFLAKE; case "coal_crawler" -> ParticleTypes.LAVA; default -> ParticleTypes.POOF; }, m.getX(), m.getY() + .3, m.getZ(), 12, .3, .2, .3, .05);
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
    /** The same as a line of words, for a command. */
    public static String checked(ServerLevel l, String city) { try { return layout(l, city); } catch (IllegalStateException e) { return e.getMessage(); } }
    /** For the check of a real city: every place of the story is there, can be stood on and has room for its fight. */
    public static String layout(ServerLevel l, String city) {
        var out = new StringBuilder("story places OK:");
        for (var tale : Plot.TALES) for (var c : tale.chapters()) if (c.city().equals(city)) for (var s : c.steps()) {
            if (s.kind().equals("do") && s.at().isEmpty()) continue;
            var all = s.kind().equals("talk") ? List.of(spot(l, city, "to_" + s.to())) : s.kind().equals("trail") ? trail(l, city, s) : List.of(spot(l, city, s.at()));
            for (int i = 0; i < all.size(); i++) {
                var q = all.get(i);
                if (!clear(l, q))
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
        for (var p : List.copyOf(l.players())) for (var tale : Plot.TALES) {
            var s = now(p, tale);
            if (s == null || !s.kind().equals("fight") || !foe.entityTags().contains(tag(s.id())) || p.distanceToSqr(foe) > CREDIT * CREDIT) continue;
            save(p, tale, t -> t.putInt("n", t.getIntOr("n", 0) + 1));
            more(p, tale, s, "beaten");
        }
    }

    // ---- commands ----

    private static void commands(RegisterCommandsEvent e) {
        var admin = Commands.literal("admin").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        admin.then(Commands.literal("next").executes(c -> next(c.getSource(), c.getSource().getPlayerOrException())).then(Commands.argument("player", EntityArgument.player()).executes(c -> next(c.getSource(), EntityArgument.getPlayer(c, "player")))));
        admin.then(Commands.literal("reset").executes(c -> reset(c.getSource(), c.getSource().getPlayerOrException())).then(Commands.argument("player", EntityArgument.player()).executes(c -> reset(c.getSource(), EntityArgument.getPlayer(c, "player")))));
        var side = Commands.literal("side");
        for (var t : Plot.TALES) if (t.side()) side.then(Commands.literal(t.id()).executes(c -> side(c.getSource(), c.getSource().getPlayerOrException(), t)).then(Commands.argument("player", EntityArgument.player()).executes(c -> side(c.getSource(), EntityArgument.getPlayer(c, "player"), t))));
        admin.then(side);
        e.getDispatcher().register(Commands.literal("story").executes(c -> { way(c.getSource().getPlayerOrException()); return 1; }).then(admin));
    }
    private static int next(CommandSourceStack from, ServerPlayer p) {
        String name = p.getGameProfile().name(); var tale = focus(p);
        if (chapter(p, tale) == null) { from.sendFailure(Component.literal(name + " has finished this story.")); return 0; }
        if (!tale.side() && !begun(p, tale)) begin(p, tale);
        else if (watching(p, tale)) { BEATS.remove(key(p, tale)); advance(p, tale); }
        else { var s = step(p, tale); finish(p, tale, s.id(), s.choices().isEmpty() ? "" : s.choices().getFirst().id()); }
        var s = step(p, tale);
        from.sendSuccess(() -> Component.literal("Story of " + name + ": " + (s == null ? "done" : "step " + (stepNumber(p, tale) + 1) + " of " + chapter(p, tale).steps().size() + ", " + s.id() + (watching(p, tale) ? ", scene playing" : ""))), true);
        return 1;
    }
    private static int reset(CommandSourceStack from, ServerPlayer p) {
        forget(p); begin(p, Plot.MAIN);
        from.sendSuccess(() -> Component.literal("Every story of " + p.getGameProfile().name() + " starts over."), true);
        return 1;
    }
    /** Starts a side story over and makes it the one {@code next} and the lights follow. */
    private static int side(CommandSourceStack from, ServerPlayer p, Plot.Tale tale) {
        save(p, tale, t -> { for (String k : List.copyOf(t.keySet())) t.remove(k); t.putBoolean("begun", true); });
        focus(p, tale); BEATS.remove(key(p, tale)); goal(p, tale);
        from.sendSuccess(() -> Component.literal("Side story " + tale.chapters().getFirst().title() + " starts for " + p.getGameProfile().name() + "."), true);
        return 1;
    }
}
