package eternia.maker;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import com.mojang.brigadier.arguments.StringArgumentType;
import eternia.economy.Money;
import eternia.folk.MadeFolk;
import eternia.folk.StoryTalk;
import eternia.fun.Fun;
import eternia.hunt.Bounties;
import eternia.rewards.Rewards;
import eternia.story.Story;
import eternia.text.Emphasis;
import eternia.text.Voice;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Plays the quests and treasure hunts that were put together in the admin panel ({@link Made}). Each player goes at their
 * own pace; those on the same step help each other in fights. Quests can be changed while somebody is doing them: a player
 * stays on their step, and one that is gone leads on to what stands in its place. Rules: docs/STORY_TOOLS.md.
 */
public final class Quests {
    private Quests() {}
    private static final String FOE = "eternia_made";
    private static final int GOLD = 0xffce71, AT_ONCE = 4;
    private static final double PLACE = 5, SPOT = 2.5, FIGHT = 20, CREDIT = 28, GONE = 44;
    /** Half seconds of sneaking that it takes to dig something up, and from how far "warmer" is heard. */
    private static final int SEARCH = 3, WARM = 40;

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "eternia");
    /** "on": what a player is doing, by quest: "step" (its number), "at" (its place in the list), "n". "view" and "marks": what their own client shows of it. */
    private static final Supplier<AttachmentType<CompoundTag>> DATA = ATTACHMENTS.register("made_quests",
        () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC.fieldOf("quests")).copyOnDeath().sync((holder, to) -> holder == to, ByteBufCodecs.COMPOUND_TAG).build());

    /** By player and quest: somebody can look for two things at once. */
    private static final Map<String, Integer> DIGGING = new HashMap<>();
    private static final Map<String, Double> FAR = new HashMap<>();

    public static void register(IEventBus bus) {
        ATTACHMENTS.register(bus);
        var game = NeoForge.EVENT_BUS;
        game.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 10 == 4) tick(p); });
        game.addListener((ServerTickEvent.Post e) -> {
            int t = e.getServer().getTickCount();
            if (t % 20 == 6) fights(e.getServer());
            if (t % 60 == 9) MadeFolk.look(e.getServer());
        });
        game.addListener(EventPriority.LOWEST, (LivingDeathEvent e) -> { if (e.getEntity().level() instanceof ServerLevel l) beaten(l, e.getEntity(), e.getSource().getEntity()); });
        game.addListener((EntityJoinLevelEvent e) -> { if (e.loadedFromDisk() && e.getEntity().entityTags().contains(FOE)) e.setCanceled(true); });
        game.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> { String id = e.getEntity().getStringUUID(); DIGGING.keySet().removeIf(k -> k.startsWith(id)); FAR.keySet().removeIf(k -> k.startsWith(id)); FELL.keySet().removeIf(k -> k.startsWith(id)); });
        game.addListener(Quests::commands);
    }

    /** Creatures of a story or a quest: they may enter the cities and fight there. */
    public static boolean foe(Entity e) { return e.entityTags().contains(Story.FOE) || e.entityTags().contains(FOE); }
    public static void forget(ServerPlayer p) { p.removeData(DATA); }

    // ---- what the player's own client shows ----

    /** One running quest as the Codex shows it. */
    public record View(String id, String title, String about, String goal, int step, int steps) {}
    public static List<View> views(Player p) {
        var out = new ArrayList<View>(); var all = p.getData(DATA).getCompoundOrEmpty("view");
        for (String id : all.keySet()) { var v = all.getCompoundOrEmpty(id); out.add(new View(id, v.getStringOr("title", ""), v.getStringOr("about", ""), v.getStringOr("goal", ""), v.getIntOr("step", 1), v.getIntOr("steps", 1))); }
        return out;
    }
    /** Whether the gold "!" stands over this character for this player. */
    public static boolean marked(Player p, String character) { return Made.words(p.getData(DATA), "marks").contains(character); }

    private static void refresh(ServerPlayer p) {
        var s = server(p); var made = Made.of(s); var view = new CompoundTag(); var marks = new net.minecraft.nbt.ListTag();
        for (String q : running(p)) {
            var quest = made.quest(q); var step = step(p, q); if (step == null) continue;
            var v = new CompoundTag(); v.putString("title", quest.getStringOr("title", "?")); v.putString("about", quest.getStringOr("about", "")); v.putString("goal", told(p, q, step));
            v.putInt("step", on(p, q).getIntOr("at", 0) + 1); v.putInt("steps", Made.steps(quest).size()); view.put(q, v);
        }
        for (String c : made.ids(Made.PEOPLE)) if (!offers(p, c).isEmpty() || at(p, c).stream().anyMatch(q -> ready(p, step(p, q)))) marks.add(StringTag.valueOf(c));
        var old = p.getData(DATA);
        if (old.getCompoundOrEmpty("view").equals(view) && old.getListOrEmpty("marks").equals(marks)) return;
        var t = old.copy(); t.put("view", view); t.put("marks", marks); p.setData(DATA, t);
    }

    // ---- where a player is ----

    /** Who was beaten in a fight that has a place, and where: while the others fight on there, it counts for them too. */
    private static final Map<String, net.minecraft.world.phys.Vec3> FELL = new HashMap<>();
    private static String key(ServerPlayer p, String q) { return p.getStringUUID() + q; }
    private static MinecraftServer server(ServerPlayer p) { return p.level().getServer(); }
    public static List<String> running(ServerPlayer p) { return List.copyOf(p.getData(DATA).getCompoundOrEmpty("on").keySet()); }
    private static CompoundTag on(ServerPlayer p, String q) { return p.getData(DATA).getCompoundOrEmpty("on").getCompoundOrEmpty(q); }
    private static void save(ServerPlayer p, String q, CompoundTag now) {
        var t = p.getData(DATA).copy(); var all = t.getCompoundOrEmpty("on").copy();
        if (now == null) all.remove(q); else all.put(q, now);
        t.put("on", all); p.setData(DATA, t);
    }
    /** The step a player is on in this quest, or null. */
    public static CompoundTag step(ServerPlayer p, String q) {
        var quest = Made.of(server(p)).quest(q); if (quest == null || !running(p).contains(q)) return null;
        var steps = Made.steps(quest); if (steps.isEmpty()) return null;
        var now = on(p, q); int i = Made.find(steps, now.getIntOr("step", 0));
        return steps.get(i >= 0 ? i : Math.clamp(now.getIntOr("at", 0), 0, steps.size() - 1));
    }
    private static String told(ServerPlayer p, String q, CompoundTag step) {
        if (Made.of(server(p)).lacks(step) != null) return "This part is **being changed**. Look again in a while.";   // whoever they had to talk to was taken out
        int n = on(p, q).getIntOr("n", 0), of = step.getIntOr("count", 1);
        return Made.of(server(p)).goal(server(p), step) + (step.getStringOr("kind", "").equals("fight") && of > 1 ? " (" + n + " of " + of + ")" : "");
    }
    /** The running quests whose step waits at this character. */
    public static List<String> at(ServerPlayer p, String character) {
        return running(p).stream().filter(q -> step(p, q) instanceof CompoundTag s && List.of("talk", "bring").contains(s.getStringOr("kind", "")) && s.getStringOr("who", "").equals(character)).toList();
    }
    /** Talking is always worth a "!", bringing something only with it in the bag. */
    private static boolean ready(ServerPlayer p, CompoundTag step) { return !step.getStringOr("kind", "").equals("bring") || carries(p, step) >= step.getIntOr("count", 1); }

    /** What this character has to offer this player. */
    public static List<String> offers(ServerPlayer p, String character) {
        var made = Made.of(server(p));
        return made.ids(Made.QUESTS).stream().filter(q -> made.quest(q).getStringOr("giver", "").equals(character) && barred(p, q) == null).toList();
    }
    /** Why this player can't begin this quest now, or null. */
    public static String barred(ServerPlayer p, String q) {
        var made = Made.of(server(p)); var quest = made.quest(q);
        if (quest == null || !quest.getBooleanOr("open", false) || made.missing(quest) != null) return "That quest is closed.";
        if (running(p).contains(q)) return "You are doing it already.";
        if (over(quest)) return "Somebody was faster. It is over.";
        var done = quest.getCompoundOrEmpty("done").getCompoundOrEmpty(p.getStringUUID());
        if (!done.isEmpty()) switch (quest.getIntOr("again", Made.ONCE)) {
            case Made.ONCE -> { return "You did that one already."; }
            case Made.DAILY -> { if (done.getLongOr("day", -1) == today(server(p))) return "You did that today. Come back tomorrow."; }
            default -> { }
        }
        return null;
    }
    private static long today(MinecraftServer s) { return s.overworld().getGameTime() / 24000; }
    /** Everyone who could win has won. */
    public static boolean over(CompoundTag quest) { int most = quest.getIntOr("winners", 0); return most > 0 && quest.getIntOr("won", 0) >= most; }

    // ---- going on ----

    public static void start(ServerPlayer p, String q) {
        var quest = Made.of(server(p)).quest(q); if (quest == null || Made.steps(quest).isEmpty()) return;
        begin(p, q, 0);
        String title = quest.getStringOr("title", "?");
        Fun.cheer(p, title.toUpperCase(java.util.Locale.ROOT), "", GOLD);
        sound(p, SoundEvents.BELL_BLOCK, .5f, .9f);
        tell(p, q, title);
    }
    private static void begin(ServerPlayer p, String q, int at) {
        var step = Made.steps(Made.of(server(p)).quest(q)).get(at);
        var t = new CompoundTag(); t.putInt("step", step.getIntOr("id", 0)); t.putInt("at", at); save(p, q, t);
        DIGGING.remove(key(p, q)); FAR.remove(key(p, q));
        refresh(p);
    }
    /** What to do now. */
    private static void tell(ServerPlayer p, String q, String title) {
        var step = step(p, q); if (step == null) return;
        var say = Voice.STORY.say(title, told(p, q, step)).from(title.isEmpty() ? Made.of(server(p)).quest(q).getStringOr("title", "?") : "New quest");
        (shown(step) ? say.button("SHOW ME THE WAY", "/quest way " + q) : say).to(p);
    }
    /** Whether the lights may lead to this step. Hidden things stay hidden unless the maker says otherwise. */
    public static boolean shown(CompoundTag step) {
        String kind = step.getStringOr("kind", "");
        return (!kind.equals("fight") || Made.placed(step)) && step.getBooleanOr("light", !kind.equals("search"));
    }
    /** Finishes the step with this number, if the player is on it. */
    public static void finish(ServerPlayer p, String q, int id) {
        var s = server(p); var made = Made.of(s); var quest = made.quest(q); var step = step(p, q);
        if (step == null || step.getIntOr("id", 0) != id || late(p, q)) return;
        var steps = Made.steps(quest); int at = Made.find(steps, id);
        var gift = Made.read(s, step, "give");
        if (!gift.isEmpty()) Rewards.give(p, gift);
        sound(p, SoundEvents.EXPERIENCE_ORB_PICKUP, .5f, 1.3f);
        String after = step.getStringOr("after", ""), kind = step.getStringOr("kind", "");
        if (!after.isEmpty() && !kind.equals("talk") && !kind.equals("bring")) Voice.STORY.say("", after.replace("{you}", p.getGameProfile().name())).from(quest.getStringOr("title", "?")).to(p);
        if (!gift.isEmpty()) Voice.COIN.say("You got " + (gift.getCount() > 1 ? gift.getCount() + " " : "") + gift.getHoverName().getString(), "").icon(gift).from(quest.getStringOr("title", "?")).to(p);
        if (at + 1 < steps.size()) { begin(p, q, at + 1); tell(p, q, ""); return; }
        save(p, q, null);
        reward(p, q, quest);
        refresh(p);
    }
    /** Takes a quest that others have won off the list, and says so. Two can do the last step in the same moment: only the first one wins. */
    public static boolean late(ServerPlayer p, String q) {
        var quest = Made.of(server(p)).quest(q); if (quest == null || !over(quest)) return false;
        Voice.STORY.say("Somebody was faster", "**" + quest.getStringOr("title", "?") + "** is over.").to(p); drop(p, q); return true;
    }
    private static void reward(ServerPlayer p, String q, CompoundTag quest) {
        FELL.remove(key(p, q));
        var s = server(p); var made = Made.of(s); String title = quest.getStringOr("title", "?"), name = p.getGameProfile().name();
        // Whoever tries their own closed quest does not count, and wins nothing from the others.
        boolean counts = quest.getBooleanOr("open", false);
        if (counts) {
            if (!quest.contains("done")) quest.put("done", new CompoundTag());
            var mine = new CompoundTag(); mine.putString("name", name); mine.putLong("day", today(s)); quest.getCompoundOrEmpty("done").put(p.getStringUUID(), mine);
            quest.putInt("won", quest.getIntOr("won", 0) + 1); made.setDirty();
        }
        var got = new ArrayList<String>();
        int coins = quest.getIntOr("coins", 0), guild = quest.getIntOr("guild", 0);
        if (coins > 0) { Money.reward(p, coins); got.add(Money.format(coins)); }
        if (guild > 0) { Bounties.esteem(p, guild); got.add(guild + (guild == 1 ? " Guild point" : " Guild points")); }
        for (var t : Made.tags(quest, "reward")) { var item = Made.read(s, t); if (item.isEmpty()) continue; got.add((item.getCount() > 1 ? item.getCount() + " " : "") + item.getHoverName().getString()); Rewards.give(p, item); }
        Fun.cheer(p, "DONE!", "**" + title + "**", GOLD);
        Fun.confetti(p.level(), p.position().add(0, 1.5, 0), 40);
        sound(p, SoundEvents.PLAYER_LEVELUP, .7f, 1.1f);
        int place = quest.getIntOr("won", 0); String came = counts && quest.getIntOr("winners", 0) > 1 ? "**You came " + place + (place == 1 ? "st" : place == 2 ? "nd" : place == 3 ? "rd" : "th") + ".** " : "";
        Voice.STORY.say(title, came + (got.isEmpty() ? "You finished it." : "{+You got " + String.join(", ", got) + ".}")).from("The end").to(p);
        if (!counts || !over(quest)) return;
        int most = quest.getIntOr("winners", 0);
        for (var o : s.getPlayerList().getPlayers()) if (o != p) { if (running(o).contains(q)) drop(o, q); Voice.STAFF.say(title, "**" + name + "** " + (most == 1 ? "was first." : "took the last prize.") + " It is over.").from("The hunt is over").to(o); }
    }
    /** Ends a quest for one player without a reward. */
    public static void drop(ServerPlayer p, String q) { FELL.remove(key(p, q)); save(p, q, null); refresh(p); }

    // ---- things to bring ----

    public static int carries(ServerPlayer p, CompoundTag step) {
        var want = Made.read(server(p), step, "want"); int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (Made.fits(want, p.getInventory().getItem(i))) n += p.getInventory().getItem(i).getCount();
        return n;
    }
    /** Takes all of it or nothing. */
    public static boolean take(ServerPlayer p, CompoundTag step) {
        int left = step.getIntOr("count", 1); if (carries(p, step) < left) return false;
        var want = Made.read(server(p), step, "want"); var bag = p.getInventory();
        for (int i = 0; i < bag.getContainerSize() && left > 0; i++) if (Made.fits(want, bag.getItem(i))) { int n = Math.min(left, bag.getItem(i).getCount()); bag.getItem(i).shrink(n); left -= n; }
        bag.setChanged(); return true;
    }

    // ---- every half second ----

    /** Also for the launch test: what half a second of play does. */
    public static void tick(ServerPlayer p) {
        if (p.isSpectator() || !p.isAlive()) return;
        var made = Made.of(server(p)); String near = nearest(p);
        for (String q : running(p)) {
            var quest = made.quest(q);
            if (quest == null || Made.steps(quest).isEmpty()) { drop(p, q); continue; }
            if (late(p, q)) continue;
            var step = step(p, q); int id = step.getIntOr("id", 0);
            if (on(p, q).getIntOr("step", 0) != id) { begin(p, q, Made.find(Made.steps(quest), id)); tell(p, q, ""); continue; }   // theirs was taken out
            if (fighting(p, step) && on(p, q).getIntOr("n", 0) >= step.getIntOr("count", 1)) { finish(p, q, id); continue; }   // the others won it while they lay there
            if (!Made.placed(step) || Made.level(server(p), step) != p.level()) continue;
            var at = Made.at(step); double flat = Math.hypot(at.x - p.getX(), at.z - p.getZ()), high = Math.abs(at.y - p.getY());
            switch (step.getStringOr("kind", "")) {
                case "go" -> { if (flat < PLACE && high < 4) finish(p, q, id); }
                case "search" -> search(p, q, step, flat, high, q.equals(near));
                default -> { }
            }
        }
        if (p.tickCount % 20 < 10 && (!running(p).isEmpty() || !made.ids(Made.QUESTS).isEmpty() || p.hasData(DATA))) refresh(p);
    }
    /** Of everything this player looks for, the quest whose spot is closest: only that one says warmer and colder. */
    private static String nearest(ServerPlayer p) {
        String best = ""; double least = Double.MAX_VALUE;
        for (String q : running(p)) {
            var step = step(p, q); if (step == null || !step.getStringOr("kind", "").equals("search") || !Made.placed(step) || Made.level(server(p), step) != p.level()) continue;
            double d = Made.at(step).distanceToSqr(p.position()); if (d < least) { least = d; best = q; }
        }
        return best;
    }
    private static void search(ServerPlayer p, String q, CompoundTag step, double flat, double high, boolean near) {
        var at = Made.at(step); var l = p.level(); double far = Math.hypot(flat, high);
        if (flat < SPOT && high < 3) {
            l.sendParticles(p, ParticleTypes.HAPPY_VILLAGER, true, true, at.x, at.y + .4, at.z, 2, .5, .2, .5, 0);
            if (!p.isShiftKeyDown()) { DIGGING.remove(key(p, q)); p.sendOverlayMessage(Emphasis.CHAT.of("{+Something is here!} Hold **sneak**.")); return; }
            int n = DIGGING.merge(key(p, q), 1, Integer::sum);
            l.sendParticles(ParticleTypes.CRIT, at.x, at.y + .2, at.z, 12, .3, .1, .3, .1); sound(p, SoundEvents.BRUSH_GENERIC, .8f, 1);
            p.sendOverlayMessage(Emphasis.CHAT.of("**Searching" + ".".repeat(n) + "**"));
            if (n < SEARCH) return;
            l.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, at.x, at.y + .5, at.z, 40, .3, .4, .3, .25); sound(p, SoundEvents.CHEST_OPEN, .8f, 1);
            finish(p, q, step.getIntOr("id", 0)); return;
        }
        DIGGING.remove(key(p, q));
        if (!near || !step.getBooleanOr("warm", true) || far > WARM) { FAR.remove(key(p, q)); return; }
        if (p.tickCount % 20 >= 10) return;
        var was = FAR.put(key(p, q), far);
        if (was == null || Math.abs(was - far) < .3) return;
        boolean closer = far < was;
        p.sendOverlayMessage(Emphasis.CHAT.of(closer ? far < 8 ? "{+Hot!}" : "{+Warmer...}" : "{-Colder...}"));
    }

    // ---- fights ----

    private static String tag(int step) { return FOE + "_" + step; }
    private static boolean fighting(ServerPlayer p, CompoundTag s) { return s != null && s.getStringOr("kind", "").equals("fight"); }
    /** Keeps a few creatures where somebody is on a fight that has a place, and sends the others away. Also for the launch test. */
    public static void fights(MinecraftServer server) {
        var busy = new HashMap<Integer, List<ServerPlayer>>();
        for (var p : List.copyOf(server.getPlayerList().getPlayers())) for (String q : running(p)) {
            var s = step(p, q); if (!fighting(p, s) || !Made.placed(s) || p.isSpectator() || !p.isAlive() || Made.level(server, s) != p.level() || p.position().distanceToSqr(Made.at(s)) > GONE * GONE) continue;
            busy.computeIfAbsent(s.getIntOr("id", 0), k -> new ArrayList<>()).add(p);
            if (p.position().distanceToSqr(Made.at(s)) > FIGHT * FIGHT) continue;
            if (p.level().getDifficulty() == Difficulty.PEACEFUL) { count(p, q, s); continue; }   // nothing can live there: it goes by itself
            int left = s.getIntOr("count", 1) - on(p, q).getIntOr("n", 0);
            if (foes(p.level(), s).size() < Math.min(AT_ONCE, left)) send(p, s);
        }
        if (server.getTickCount() % 100 < 20) for (var l : server.getAllLevels()) for (var p : l.players()) for (var m : l.getEntitiesOfClass(Mob.class, new AABB(p.blockPosition()).inflate(64), m -> m.entityTags().contains(FOE)))
            if (busy.keySet().stream().noneMatch(id -> m.entityTags().contains(tag(id)))) { l.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + .5, m.getZ(), 10, .3, .4, .3, 0); m.discard(); }
    }
    public static List<Mob> foes(ServerLevel l, CompoundTag s) { return l.getEntitiesOfClass(Mob.class, new AABB(Made.block(s)).inflate(GONE), m -> m.isAlive() && m.entityTags().contains(tag(s.getIntOr("id", 0)))); }
    private static void send(ServerPlayer p, CompoundTag s) {
        var l = p.level(); var kind = Made.foe(s.getStringOr("foe", "")); if (kind == null) return;
        if (!(kind.create(l, EntitySpawnReason.EVENT) instanceof Mob m)) return;
        // As strong as whoever made the quest meant it to be.
        m.addTag(FOE); m.addTag(tag(s.getIntOr("id", 0))); eternia.progress.Awakened.ordinary(m); var r = l.getRandom(); var middle = Made.block(s);
        for (int i = 0; i < 40; i++) {
            var q = middle.offset(r.nextInt(13) - 6, 0, r.nextInt(13) - 6);
            for (int dy = 2; dy >= -3; dy--) {
                var at = q.above(dy); if (!l.getBlockState(at.below()).isFaceSturdy(l, at.below(), net.minecraft.core.Direction.UP)) continue;
                m.snapTo(at.getX() + .5, at.getY(), at.getZ() + .5, r.nextFloat() * 360, 0);
                if (!l.noCollision(m) || i < 30 && m.distanceToSqr(p) < 9) continue;
                net.neoforged.neoforge.event.EventHooks.finalizeMobSpawn(m, l, l.getCurrentDifficultyAt(at), EntitySpawnReason.EVENT, null);
                m.setPersistenceRequired(); l.addFreshEntity(m); m.setTarget(p);
                l.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + .5, m.getZ(), 12, .3, .4, .3, .02);
                return;
            }
        }
        m.discard();
    }
    private static void beaten(ServerLevel l, LivingEntity dead, Entity by) {
        if (dead instanceof Player) { if (dead instanceof ServerPlayer p) fell(p); return; }
        String kind = Made.key(dead.getType());
        var all = new ArrayList<>(l.players());
        if (by instanceof ServerPlayer first && all.remove(first)) all.addFirst(first);   // where only one can win, it is the one who struck
        for (var p : all) for (String q : running(p)) {
            var s = step(p, q); if (!fighting(p, s)) continue;
            if (Made.placed(s) ? dead.entityTags().contains(tag(s.getIntOr("id", 0))) && p.distanceToSqr(dead) < CREDIT * CREDIT : by == p && kind.equals(s.getStringOr("foe", ""))) count(p, q, s);
        }
        if (!FELL.isEmpty() && dead.entityTags().contains(FOE)) for (var p : List.copyOf(l.getServer().getPlayerList().getPlayers())) for (String q : running(p)) {
            var s = step(p, q); if (!fighting(p, s) || !Made.placed(s) || !dead.entityTags().contains(tag(s.getIntOr("id", 0))) || !(FELL.get(key(p, q)) instanceof net.minecraft.world.phys.Vec3 at) || at.distanceTo(Made.at(s)) > GONE) continue;
            if (p.level() != l || !p.isAlive() || p.distanceToSqr(dead) >= CREDIT * CREDIT) count(p, q, s);   // whoever is back was counted above
        }
    }
    private static void fell(ServerPlayer p) {
        for (String q : running(p)) {
            var s = step(p, q); if (!fighting(p, s) || !Made.placed(s) || Made.level(server(p), s) != p.level() || p.position().distanceTo(Made.at(s)) > GONE) continue;
            FELL.put(key(p, q), Made.at(s));
            boolean more = p.level().players().stream().anyMatch(o -> o != p && o.isAlive() && running(o).contains(q) && fighting(o, step(o, q)) && o.position().distanceTo(Made.at(s)) <= GONE);
            if (more) Voice.STORY.say("The others fight on", "{+It counts for you too}, until they win or fall.").from(Made.of(server(p)).quest(q).getStringOr("title", "?")).to(p);
        }
    }
    /** Whether something is handed over at the end of this step. */
    private static boolean keeps(ServerPlayer p, String q, CompoundTag s) { return s.contains("give") || Made.steps(Made.of(server(p)).quest(q)).getLast().getIntOr("id", 0) == s.getIntOr("id", 0); }
    private static void count(ServerPlayer p, String q, CompoundTag s) {
        var t = on(p, q).copy(); int n = t.getIntOr("n", 0) + 1, of = s.getIntOr("count", 1); t.putInt("n", n); save(p, q, t);
        if (n >= of && !p.isAlive() && keeps(p, q, s)) return;   // whoever wakes up first has hands to take it
        if (n >= of) finish(p, q, s.getIntOr("id", 0)); else { p.sendOverlayMessage(Emphasis.CHAT.of("**" + n + " of " + of + "** beaten")); refresh(p); }
    }

    // ---- the way ----

    /** Lights the way to what is next, and says it again. */
    public static void way(ServerPlayer p, String q) {
        var step = step(p, q); if (step == null) { Voice.STORY.say("", "You are not doing that one.").to(p); return; }
        var s = server(p); var made = Made.of(s); String goal = told(p, q, step), kind = step.getStringOr("kind", ""); CompoundTag to = null;
        if (shown(step)) to = kind.equals("talk") || kind.equals("bring") ? made.person(step.getStringOr("who", "")) : step;
        String where = "";
        if (to != null && Made.placed(to)) {
            if (Made.level(s, to) != p.level()) where = " {-It is in another world.}";
            else {
                var at = Made.at(to); int far = (int) at.distanceTo(p.position());
                if (far < 6) where = " {+It's right here.}";
                else { StoryTalk.light(p, path(p.level(), p.position(), at)); where = " {+Follow the lights:} **" + far + " blocks** " + StoryTalk.side(at.x - p.getX(), at.z - p.getZ()) + "."; }
            }
        } else if (kind.equals("search")) where = " No lights this time: **find it yourself.**";
        Voice.STORY.say("", goal + where).from(made.quest(q).getStringOr("title", "?")).to(p);
    }
    /** Straight there, over hills instead of through them where both ends lie under the open sky. */
    private static List<BlockPos> path(ServerLevel l, Vec3 from, Vec3 to) {
        boolean open = l.canSeeSky(BlockPos.containing(from).above()) && eternia.world.Loaded.column(l, BlockPos.containing(to)) && l.canSeeSky(BlockPos.containing(to).above());
        var out = new ArrayList<BlockPos>(); double far = Math.min(600, from.distanceTo(to)), all = from.distanceTo(to);
        for (double d = 4; d < far; d += 4) {
            var q = BlockPos.containing(from.lerp(to, d / all));
            if (open && eternia.world.Loaded.column(l, q)) q = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, q);
            out.add(q);
        }
        if (far == all) out.add(BlockPos.containing(to));
        return out;
    }

    /** Tells everybody about a quest, with a button to begin it at once. */
    public static void invite(MinecraftServer s, String q) {
        var quest = Made.of(s).quest(q); String title = quest.getStringOr("title", "?"), about = quest.getStringOr("about", ""); int most = quest.getIntOr("winners", 0);
        String line = (about.isEmpty() ? "Something is waiting to be found." : about) + (most == 1 ? " **Only the first one wins.**" : most > 1 ? " **Only the first " + most + " win.**" : "");
        for (var p : s.getPlayerList().getPlayers()) if (barred(p, q) == null) { Fun.cheer(p, title.toUpperCase(java.util.Locale.ROOT), line, GOLD); Voice.STAFF.say(title, line).from("Who wants to come?").button("I'M IN", "/quest join " + q).to(p); }
    }

    private static void commands(RegisterCommandsEvent e) {
        var id = (Supplier<com.mojang.brigadier.builder.RequiredArgumentBuilder<net.minecraft.commands.CommandSourceStack, String>>) () -> argument("quest", StringArgumentType.word());
        e.getDispatcher().register(literal("quest").executes(c -> {
            var p = c.getSource().getPlayerOrException(); var all = running(p);
            if (all.isEmpty()) Voice.STORY.say("No quest right now", "Look for people with a gold **!** over their head.").to(p); else all.forEach(q -> way(p, q));
            return all.size();
        }).then(literal("way").then(id.get().executes(c -> { way(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "quest")); return 1; })))
            .then(literal("drop").then(id.get().executes(c -> {
                var p = c.getSource().getPlayerOrException(); String q = StringArgumentType.getString(c, "quest"); if (!running(p).contains(q)) return 0;
                drop(p, q); return 1;
            }))).then(literal("join").then(id.get().executes(c -> {
                // Only what an operator invited everyone to. The rest starts with the person who asks for help.
                var p = c.getSource().getPlayerOrException(); String q = StringArgumentType.getString(c, "quest"); var quest = Made.of(server(p)).quest(q);
                String no = quest == null || !quest.getBooleanOr("invited", false) ? "That quest is closed." : eternia.creation.Creation.pending(p) ? "Choose who you are first." : barred(p, q);
                if (no != null) { Voice.STORY.say("", no).to(p); return 0; }
                start(p, q); return 1;
            }))));
    }

    private static void sound(ServerPlayer p, net.minecraft.sounds.SoundEvent s, float volume, float pitch) { p.level().playSound(null, p.blockPosition(), s, SoundSource.PLAYERS, volume, pitch); }
}
