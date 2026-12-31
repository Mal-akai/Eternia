package eternia.folk;

import eternia.economy.Money;
import eternia.hunt.Bounties;
import eternia.playtest.TestMenu;
import eternia.rewards.Rewards;
import eternia.text.Emphasis;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CropBlock;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * A player's part in Veyr: citizen, member of a Great House, Noble of Veyr (docs/HOUSES.md, lore: docs/lore/VEYR.md).
 * Four things that are kept apart on purpose: citizenship, house and rank, the honour, and later an office. None of them
 * makes anyone stronger in a fight. Merit is what someone did for the city and is never lost; Service is what they did for
 * one house, and every house remembers it when they leave. PROVISIONAL: every number.
 */
public final class Civic {
    private Civic() {}
    /** Merit, and in a member's own house Service, for a favour, a piece of house work and a step of everyday deeds. */
    static final int FAVOUR = 3, WORK = 5, DEED = 1;
    /** What counts at most in a day. */
    static final int FAVOURS_A_DAY = 5, DEEDS_A_DAY = 5;
    /** Merit for the oath (three favours) and for the honour, and how many good friends must speak for a Noble. */
    static final int OATH = 9, HONOUR = 300, WITNESSES = 3;
    /** Citizens pay this much less for services in Veyr. */
    static final float CITIZEN_PRICE = .05f;
    static final String[] RANKS = {"Member", "Fellow", "Steward"};
    static final int[] NEEDS = {0, 50, 150};
    /** Copper for finishing all of a day's work, by rank. */
    static final int[] BONUS = {10, 30, 60};
    static final String CITY = "veyr";

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, "eternia");
    /**
     * Per city id: "citizen", "joined", "left", "noble" (the day, from 1), "merit", "house", "trial" (the house being tried for),
     * "service" and "told" (rank already celebrated) per house, "letter" (task being carried), and "today": "day", "done" (task
     * ids), "favours", "deeds", "part", "lands". Kept through death, gone with the character.
     */
    static final Supplier<AttachmentType<CompoundTag>> DATA = ATTACHMENTS.register("civic",
        () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC.fieldOf("civic")).copyOnDeath().build());

    // ---- what is known of a player ----

    static CompoundTag of(ServerPlayer p) { return p.hasData(DATA) ? p.getData(DATA).getCompoundOrEmpty(CITY).copy() : new CompoundTag(); }
    private static void save(ServerPlayer p, CompoundTag t) { var all = p.getData(DATA); all.put(CITY, t); p.setData(DATA, all); }
    /** Saves something others can see: the register, the name in the player list and the player's own page follow. */
    private static void changed(ServerPlayer p, CompoundTag t) { save(p, t); publish(p); }
    private static void publish(ServerPlayer p) {
        var t = of(p); String house = t.getStringOr("house", "");
        Register.write(p.level().getServer(), CITY, p.getUUID(), t.getLongOr("citizen", 0) == 0 ? null
            : new Register.Entry(Talk.you(p), t.getLongOr("citizen", 0), house, Math.max(0, rank(t)), service(t, house), t.getLongOr("noble", 0) > 0, t.getIntOr("merit", 0)));
        p.refreshTabListName();
        send(p, "", false);
    }
    public static boolean citizen(ServerPlayer p) { return p.hasData(DATA) && p.getData(DATA).getCompoundOrEmpty(CITY).getLongOr("citizen", 0) > 0; }
    public static boolean noble(ServerPlayer p) { return of(p).getLongOr("noble", 0) > 0; }
    public static int merit(ServerPlayer p) { return of(p).getIntOr("merit", 0); }
    /** The player's Great House, or null. */
    public static Cast.House house(ServerPlayer p) { return p.hasData(DATA) ? Cast.HOUSES.get(p.getData(DATA).getCompoundOrEmpty(CITY).getStringOr("house", "")) : null; }
    static int service(CompoundTag t, String house) { return t.getCompoundOrEmpty("service").getIntOr(house, 0); }
    static int rankAt(int service) { int r = 0; while (r + 1 < NEEDS.length && service >= NEEDS[r + 1]) r++; return r; }
    static int rank(CompoundTag t) { String h = t.getStringOr("house", ""); return h.isEmpty() ? -1 : rankAt(service(t, h)); }
    /** 0 Member, 1 Fellow, 2 Steward, or -1 without a house. */
    public static int rank(ServerPlayer p) { return rank(of(p)); }
    /** "Noble of Veyr", "Fellow of House Hearth", "Citizen of Veyr", or "". */
    public static String title(ServerPlayer p) {
        var h = house(p);
        return Crown.rules(p) ? Crown.title(p.level().getServer()) : noble(p) ? "Noble of Veyr" : h != null ? RANKS[rank(p)] + " of " + h.name() : citizen(p) ? "Citizen of Veyr" : "";
    }
    /** What the player's house and the ruler's promises add to this kind of {@link eternia.progress.Crafts}, in its own unit. */
    public static int craft(ServerPlayer p, String kind) { return perk(p, kind) + Crown.craft(p, kind); }
    /** The house's own part of it. */
    static int perk(ServerPlayer p, String kind) {
        var h = house(p); if (h == null) return 0;
        var gives = Houses.ALL.get(h.id());
        return gives.craft().equals(kind) ? gives.perk()[rank(p)] : 0;
    }
    /** Coins for a quest, a favour or house work, with what House Measure adds. */
    public static int coins(ServerPlayer p, int copper) { return copper + Math.round(copper * craft(p, "") / 100f); }

    /** A new character has done nothing for the city yet. */
    public static void forget(ServerPlayer p) { p.removeData(DATA); p.removeData(Bonds.DATA); publish(p); Crown.gone(p); }
    /** Merit for serving the city itself. An operator's way to a citizen, too. */
    static void serve(ServerPlayer p, int merit) { grant(p); earn(p, of(p), merit, 0); }
    static void mark(ServerPlayer p, String what) { var t = of(p); t.putBoolean(what, true); save(p, t); }

    // ---- merit and service ----

    private static CompoundTag today(ServerPlayer p, CompoundTag t) {
        var d = t.getCompoundOrEmpty("today"); long day = Bonds.today(p) + 1;
        if (d.getLongOr("day", 0) == day) return d;
        d = new CompoundTag(); d.putLong("day", day);
        return d;
    }
    static boolean done(ServerPlayer p, String task) { return today(p, of(p)).getCompoundOrEmpty("done").contains(task); }

    /** Adds Merit and, for a member, Service. Celebrates a new rank. */
    private static void earn(ServerPlayer p, CompoundTag t, int merit, int service) {
        int before = t.getIntOr("merit", 0), now = before + merit;
        t.putInt("merit", now);
        String id = t.getStringOr("house", "");
        if (service > 0 && !id.isEmpty()) { var all = t.getCompoundOrEmpty("service"); all.putInt(id, all.getIntOr(id, 0) + service); t.put("service", all); }
        int rank = rank(t); var told = t.getCompoundOrEmpty("told"); int was = told.getIntOr(id, 0);
        boolean risen = rank > was;
        if (risen) { told.putInt(id, rank); t.put("told", told); }
        changed(p, t);
        if (before < OATH && now >= OATH && t.getLongOr("citizen", 0) == 0) p.sendSystemMessage(Emphasis.CHAT.of("{+Veyr knows your name now!} Ask **Oswin Vale** in the palace to make you a **citizen**."));
        if (before < HONOUR && now >= HONOUR && t.getLongOr("noble", 0) == 0) p.sendSystemMessage(Emphasis.CHAT.of("{+You have done enough to be named a Noble of Veyr!} Talk to **Thalen Oakhart** in the palace."));
        if (risen) for (int r = was + 1; r <= rank; r++) risen(p, Cast.HOUSES.get(id), r);
    }
    private static void risen(ServerPlayer p, Cast.House h, int rank) {
        Rewards.give(p, Rewards.satchel(rank == 1 ? Rewards.Tier.UNCOMMON : Rewards.Tier.RARE));
        if (rank == 1) Rewards.give(p, new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("eternia", "house_" + h.id() + "_crest"))));
        String gives = Houses.ALL.get(h.id()).gives(rank);
        eternia.fun.Fun.cheer(p, RANKS[rank].toUpperCase(java.util.Locale.ROOT) + " OF " + h.name().toUpperCase(java.util.Locale.ROOT) + "!", gives + ".", 0x6fe08a);
        p.sendSystemMessage(Emphasis.CHAT.of("{+You are now a " + RANKS[rank] + " of " + h.name() + "!} You got a **satchel**" + (rank == 1 ? " and the **house crest**" : "") + ". " + gives + "."));
    }

    /** A favour done for someone in Veyr. Returns the Merit it gave: only the first few of a day count. */
    static int helped(ServerPlayer p, Persona who) {
        if (who.village() || !who.city().equals("veyr")) return 0;
        var t = of(p); var d = today(p, t); int n = d.getIntOr("favours", 0);
        if (n >= FAVOURS_A_DAY) return 0;
        d.putInt("favours", n + 1); t.put("today", d);
        String mine = t.getStringOr("house", "");
        earn(p, t, FAVOUR, !mine.isEmpty() && mine.equals(Cast.houseOf(who.key())) ? FAVOUR : 0);
        return FAVOUR;
    }

    /** Something a member does anyway that serves their house, such as harvesting for Hearth. */
    public static void did(ServerPlayer p, String deed) {
        var mine = house(p);
        if (mine == null || p.isCreative() || p.isSpectator()) return;
        var h = Houses.ALL.get(mine.id()); Integer worth = h.count().get(deed);
        if (worth == null) return;
        var t = of(p); var d = today(p, t); int steps = d.getIntOr("deeds", 0);
        if (steps >= DEEDS_A_DAY) return;
        int part = d.getIntOr("part", 0) + worth, up = Math.min(part / h.step(), DEEDS_A_DAY - steps);
        d.putInt("part", steps + up >= DEEDS_A_DAY ? 0 : part - up * h.step()); d.putInt("deeds", steps + up); t.put("today", d);
        if (up == 0) { save(p, t); return; }
        earn(p, t, DEED * up, DEED * up);
        p.sendOverlayMessage(Emphasis.CHAT.of("{+" + up * DEED + " Service} for " + mine.name() + " (" + (steps + up) + " of " + DEEDS_A_DAY + " today)"));
    }

    // ---- the oath, a house, the honour ----

    /** Three favours, or the trust of the Guild from rank D. */
    static boolean trusted(ServerPlayer p) { return merit(p) >= OATH || Bounties.rankOf(p) >= Talk.AUDIENCE; }
    static boolean swear(ServerPlayer p) {
        if (citizen(p) || !trusted(p)) return false;
        var t = of(p); t.putLong("citizen", Bonds.today(p) + 1); changed(p, t);
        eternia.fun.Fun.cheer(p, "CITIZEN OF VEYR!", "You may **join a Great House**, and services cost {+5% less}.", 0xeac27c);
        return true;
    }
    /** Takes up a house's first task. */
    static void attempt(ServerPlayer p, String house) {
        var t = of(p); var task = Houses.ALL.get(house).trial();
        t.putString("trial", house);
        if (task.carries()) t.putString("letter", task.id()); else if (Houses.task(t.getStringOr("letter", "")) != null) t.remove("letter");
        changed(p, t);
    }
    /** Whether this player may start at a new house: not on the day they left one. */
    static boolean free(ServerPlayer p) { return of(p).getLongOr("left", 0) != Bonds.today(p) + 1; }
    static void join(ServerPlayer p, String house) {
        var t = of(p); var h = Cast.HOUSES.get(house);
        boolean first = !t.getCompoundOrEmpty("told").contains(house);
        t.putString("house", house); t.putLong("joined", Bonds.today(p) + 1); t.remove("trial"); t.remove("letter");
        if (first) { var told = t.getCompoundOrEmpty("told"); told.putInt(house, 0); t.put("told", told); }
        changed(p, t);
        if (first) Rewards.give(p, new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("eternia", "house_" + house + "_banner"))));
        eternia.fun.Fun.cheer(p, "WELCOME TO " + h.name().toUpperCase(java.util.Locale.ROOT) + "!", Houses.ALL.get(house).gives(rank(p)) + ".", 0xeac27c);
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, .7f, 1.2f);
        p.sendSystemMessage(Emphasis.CHAT.of("{+You joined " + h.name() + "!} Ask in its hall for **work every day**. Type **/veyr** to see your rank."));
    }
    static void leave(ServerPlayer p) {
        var t = of(p); t.remove("house"); t.remove("letter"); t.remove("trial"); t.putLong("left", Bonds.today(p) + 1);
        changed(p, t);
    }
    /** Good friends in Veyr outside the player's own house: the people who can speak for them. */
    static int witnesses(ServerPlayer p) {
        String mine = of(p).getStringOr("house", ""); int n = 0;
        var who = Bonds.all(p).getCompoundOrEmpty("who");
        for (String key : who.keySet()) if (!village(key) && Persona.city(key).equals("veyr") && Bonds.level(p, key) >= 2 && (mine.isEmpty() || !mine.equals(Cast.houseOf(key)))) n++;
        return n;
    }
    /** Villagers' friendships are kept under their id, those of Veyr's people under their place in the city. */
    private static boolean village(String key) { try { UUID.fromString(key); return true; } catch (IllegalArgumentException e) { return false; } }
    static boolean ennoble(ServerPlayer p) {
        if (!citizen(p) || noble(p) || merit(p) < HONOUR || witnesses(p) < WITNESSES) return false;
        var t = of(p); t.putLong("noble", Bonds.today(p) + 1); changed(p, t);
        Rewards.give(p, Rewards.satchel(Rewards.Tier.EPIC));
        Rewards.give(p, new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("eternia", "noble_banner"))));
        eternia.fun.Fun.cheer(p, "NOBLE OF VEYR!", "Nobody is born to it. **You earned it.**", 0xffd35a);
        p.level().getServer().getPlayerList().broadcastSystemMessage(Emphasis.CHAT.of("The bells of Veyr are ringing. **" + Talk.you(p) + "** is now a {+Noble of Veyr}!"), false);
        return true;
    }

    // ---- the day's work ----

    static List<Lines.Favour> work(ServerPlayer p, String house) { return Houses.ALL.get(house).today(p.level().getServer().overworld().getSeed(), Bonds.today(p)); }
    static int left(ServerPlayer p, String house) { return (int) work(p, house).stream().filter(w -> !done(p, w.id())).count(); }
    /** The message the player carries for a house, or null. */
    static Lines.Favour letter(ServerPlayer p) { return Houses.task(of(p).getStringOr("letter", "")); }
    static void letter(ServerPlayer p, String task) { var t = of(p); t.putString("letter", task); changed(p, t); }

    /** Pays for a piece of work and says so. */
    static String worked(ServerPlayer p, Lines.Favour w) {
        var t = of(p); var d = today(p, t); var done = d.getCompoundOrEmpty("done");
        done.putBoolean(w.id(), true); d.put("done", done); t.put("today", d);
        if (t.getStringOr("letter", "").equals(w.id())) t.remove("letter");
        int copper = coins(p, w.coins());
        Money.reward(p, copper);
        earn(p, t, WORK, WORK);
        String out = "{+You got " + Money.format(copper) + " and " + WORK + " Service.}";
        var mine = house(p);
        if (mine != null && left(p, mine.id()) == 0 && !done(p, "all")) {
            t = of(p); d = today(p, t); done = d.getCompoundOrEmpty("done"); done.putBoolean("all", true); d.put("done", done); t.put("today", d); save(p, t);
            int more = coins(p, BONUS[rank(p)]);
            Money.reward(p, more);
            out += " **All of today's work is done**, so here's {+" + Money.format(more) + " more}.";
        }
        return out;
    }
    /** Words or goods carried here for a house: they answer, and it counts. Null if there were none. */
    static String delivered(ServerPlayer p, Persona who) {
        var w = letter(p);
        if (w == null || who.village() || !w.isTo(who)) return null;
        var t = of(p); String trial = t.getStringOr("trial", "");
        if (!trial.isEmpty() && Houses.ALL.get(trial).trial() == w) return w.reply() + " " + passed(p, trial);
        if (house(p) == null) { t.remove("letter"); changed(p, t); return null; }
        return w.reply() + " " + worked(p, w);
    }
    /** The first task is done. */
    static String passed(ServerPlayer p, String house) {
        int copper = Houses.ALL.get(house).trial().coins();
        Money.reward(p, copper);
        var t = of(p); t.putInt("merit", t.getIntOr("merit", 0) + WORK); save(p, t);
        join(p, house);
        return "{+You are a Member of " + Cast.HOUSES.get(house).name() + " now, and you got " + Money.format(copper) + ".}";
    }

    // ---- the page ----

    /** What to do next, in one line. */
    static String next(ServerPlayer p) {
        var l = p.level().getServer().overworld();
        if (!eternia.city.Capital.ready(l)) return "{-This world has no Veyr.} It was made before the city.";
        if (!eternia.city.Capital.modern(l)) return "{-This world has the first Veyr, without the Great Houses.} An operator can build the new one with **/capital rebuild**.";
        var t = of(p); var letter = letter(p); String trial = t.getStringOr("trial", "");
        if (letter != null) return "Talk to **" + Talk.whom(letter.to()) + "**. A guard shows you the way.";
        String crown = Crown.next(p); if (!crown.isEmpty()) return crown;
        if (!citizen(p)) return trusted(p) ? "Ask **Oswin Vale** in the palace to make you a **citizen**." : "**Do favours for people in Veyr** (" + merit(p) / FAVOUR + " of 3). Then you can become a **citizen**.";
        var mine = house(p);
        if (mine == null) return !trial.isEmpty() ? "Bring **" + Houses.ALL.get(trial).trial().what() + "** to **" + head(trial).name() + "** in the hall of " + Cast.HOUSES.get(trial).name() + "."
            : "Pick a **Great House** and talk to its **Head** in its hall. Or stay independent. That's allowed!";
        int left = left(p, mine.id());
        if (left > 0) return "**" + left + (left == 1 ? " piece" : " pieces") + " of work** left today. Talk to **" + head(mine.id()).name() + "** in the hall.";
        return "{+All of today's work is done.} There is new work every Minecraft day.";
    }
    static Cast head(String house) { return Cast.PEOPLE.values().stream().filter(c -> c.role().equals("househead") && c.house().equals(house)).findFirst().orElseThrow(); }

    /** Sends the page of a house, or for "" of the player's own. {@code open} false only keeps the player's own page up to date. */
    static void send(ServerPlayer p, String which, boolean open) {
        if (p.connection == null || !open && !eternia.city.Capital.ready(p.level().getServer().overworld())) return;
        var t = of(p); String mine = t.getStringOr("house", ""), id = Cast.HOUSES.containsKey(which) ? which : !mine.isEmpty() ? mine : t.getStringOr("trial", "hearth");
        if (!Cast.HOUSES.containsKey(id)) id = "hearth";
        final String at = id;
        var h = Houses.ALL.get(id); boolean member = id.equals(mine);
        int service = service(t, id), rank = member ? rankAt(service) : -1, top = member && rank + 1 < NEEDS.length ? NEEDS[rank + 1] : 0;
        var d = today(p, t); var rows = new ArrayList<HouseSync.Row>();
        for (var w : member ? work(p, id) : List.<Lines.Favour>of())
            rows.add(new HouseSync.Row(errand(w), done(p, w.id()), w.carries() ? t.getStringOr("letter", "").equals(w.id()) ? "carrying" : "" : Talk.have(p, w) + "/" + w.count()));
        var people = Register.citizens(p.level().getServer(), CITY).values().stream().filter(e -> e.house().equals(at)).sorted(Comparator.comparingInt((Register.Entry e) -> -e.service()))
            .limit(5).map(e -> e.name() + ", " + RANKS[Math.clamp(e.rank(), 0, 2)]).toList();
        var house = Cast.HOUSES.get(id); String title = title(p);
        PacketDistributor.sendToPlayer(p, new HouseSync(open, id, house.name(), house.motto(), house.about(), head(id).name(), title.isEmpty() ? "Visitor" : title, next(p), citizen(p), mine, rank, service, member ? NEEDS[rank] : 0, top,
            t.getIntOr("merit", 0), rows, h.deeds(), member ? d.getIntOr("deeds", 0) : 0, member ? d.getIntOr("part", 0) : 0, h.step(), List.of(h.gives(0), h.gives(1), h.gives(2)), people));
    }
    static String errand(Lines.Favour w) { return w.carries() ? "Talk to " + Talk.title(w.to()) : "Bring " + w.what(); }

    // ---- wiring ----

    static void register(IEventBus bus) {
        ATTACHMENTS.register(bus);
        var game = NeoForge.EVENT_BUS;
        game.addListener((PlayerEvent.PlayerLoggedInEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) publish(p); });
        game.addListener((PlayerEvent.TabListNameFormat e) -> {
            if (!(e.getEntity() instanceof ServerPlayer p) || !citizen(p)) return;
            var h = house(p); var name = e.getDisplayName() == null ? Component.literal(Talk.you(p)) : e.getDisplayName().copy();
            String tag = Crown.rules(p) ? Crown.title(p.level().getServer()) : (noble(p) ? "Noble" : "") + (noble(p) && h != null ? ", " : "") + (h != null ? h.name().replace("House ", "") : "");
            if (!tag.isEmpty()) e.setDisplayName(name.append(Component.literal(" (" + tag + ")").withColor(noble(p) || Crown.rules(p) ? 0xffd35a : 0xc8b48c)));
        });
        // A house's crest on a wall is its book.
        game.addListener((PlayerInteractEvent.RightClickBlock e) -> {
            String id = BuiltInRegistries.BLOCK.getKey(e.getLevel().getBlockState(e.getPos()).getBlock()).getPath();
            if (!id.startsWith("house_") || !id.endsWith("_crest") || e.getEntity().isSecondaryUseActive()) return;
            e.setCanceled(true); e.setCancellationResult(InteractionResult.SUCCESS);
            if (e.getHand() == InteractionHand.MAIN_HAND && e.getEntity() instanceof ServerPlayer p) send(p, id.substring(6, id.length() - 6), true);
        });
        // What members do anyway.
        game.addListener(EventPriority.LOWEST, (BlockDropsEvent e) -> {
            if (!(e.getBreaker() instanceof ServerPlayer p) || house(p) == null) return;
            var s = e.getState(); var self = s.getBlock().asItem();
            if (s.getBlock() instanceof CropBlock c && c.isMaxAge(s)) did(p, "crop");
            else if (eternia.world.Flora.ripe(s)) did(p, "herb");
            else if (s.is(Tags.Blocks.ORES)) { if (!e.getDrops().isEmpty() && e.getDrops().stream().noneMatch(x -> x.getItem().is(self))) did(p, "ore"); }   // an ore that comes out whole could be put down again
            else if (s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.BASE_STONE_NETHER)) did(p, "stone");
        });
        game.addListener(EventPriority.LOWEST, (LivingDeathEvent e) -> {
            if (e.getSource().getEntity() instanceof ServerPlayer p && e.getEntity() instanceof Mob m && m instanceof Enemy && m.getSpawnType() != EntitySpawnReason.SPAWNER && m.getSpawnType() != EntitySpawnReason.TRIAL_SPAWNER) did(p, "slay");
        });
        game.addListener(EventPriority.LOWEST, (BabyEntitySpawnEvent e) -> { if (e.getCausedByPlayer() instanceof ServerPlayer p) did(p, "breed"); });
        game.addListener((TradeWithVillagerEvent e) -> { if (e.getEntity() instanceof ServerPlayer p) did(p, "trade"); });
        game.addListener((PlayerTickEvent.Post e) -> { if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 40 == 0 && house(p) != null) land(p); });
        game.addListener(Civic::commands);
        TestMenu.add("Me", "Citizen of Veyr", "Makes you a citizen at once.", "people admin civic citizen");
        for (var h : Cast.HOUSES.values()) TestMenu.add("Me", "Join " + h.name(), "Citizen and Member at once.", "people admin civic join " + h.id());
        TestMenu.add("Me", "50 more Service", "For your Great House. 50 is Fellow, 150 is Steward.", "people admin civic service 50");
        TestMenu.add("Me", "Noble of Veyr", "Needs no friends and no Merit.", "people admin civic noble");
        TestMenu.add("Me", "Next day's house work", "Today's work can be done again.", "people admin civic day");
        TestMenu.add("Me", "Forget Veyr", "No citizen, no house, no Merit, no friends.", "people admin civic forget", TestMenu.CONFIRM);
    }
    /** For Horizon: every kind of land once a day. Where the day begins is no journey. */
    private static void land(ServerPlayer p) {
        if (!Houses.ALL.get(house(p).id()).count().containsKey("land")) return;
        var key = p.level().getBiome(p.blockPosition()).unwrapKey().map(k -> k.identifier().toString()).orElse("");
        var t = of(p); var d = today(p, t); var seen = d.getCompoundOrEmpty("lands");
        if (key.isEmpty() || seen.contains(key)) return;
        boolean first = seen.isEmpty();
        seen.putBoolean(key, true); d.put("lands", seen); t.put("today", d); save(p, t);
        if (!first) did(p, "land");
    }

    private static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("veyr").executes(c -> { send(c.getSource().getPlayerOrException(), "", true); return 1; }));
        var join = Commands.literal("join");
        for (String id : Cast.HOUSES.keySet()) join.then(Commands.literal(id).executes(c -> { var p = c.getSource().getPlayerOrException(); grant(p); join(p, id); return 1; }));
        e.getDispatcher().register(Commands.literal("people").then(Commands.literal("admin").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).then(Commands.literal("civic")
            .then(Commands.literal("citizen").executes(c -> { grant(c.getSource().getPlayerOrException()); return 1; }))
            .then(join)
            .then(Commands.literal("service").then(Commands.argument("points", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 1000)).executes(c -> {
                var p = c.getSource().getPlayerOrException(); int n = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "points");
                if (house(p) == null) { c.getSource().sendFailure(Component.literal("Join a Great House first.")); return 0; }
                earn(p, of(p), n, n); return n;
            })))
            .then(Commands.literal("noble").executes(c -> { var p = c.getSource().getPlayerOrException(); grant(p); var t = of(p); t.putLong("noble", Bonds.today(p) + 1); changed(p, t); return 1; }))
            .then(Commands.literal("day").executes(c -> { var p = c.getSource().getPlayerOrException(); var t = of(p); t.remove("today"); t.remove("left"); changed(p, t); return 1; }))
            .then(Commands.literal("forget").executes(c -> { forget(c.getSource().getPlayerOrException()); return 1; })))));
    }
    private static void grant(ServerPlayer p) { if (citizen(p)) return; var t = of(p); t.putLong("citizen", Bonds.today(p) + 1); changed(p, t); }
}
