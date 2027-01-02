package eternia.family;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import eternia.creation.Creation;
import eternia.creation.WhiteRoom;
import eternia.family.Kin.Person;
import eternia.family.Kin.Stage;
import eternia.folk.Citizen;
import eternia.folk.Look;
import eternia.folk.Relatives;
import eternia.look.Self;
import eternia.playtest.TestMenu;
import eternia.text.Emphasis;
import eternia.text.Voice;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Getting married and having children (GOD/Noxys, 2 Jan 2027: "players can have children that are actually compatible and
 * has stats and can grow up and do its own things"). Who belongs to whom is {@link Kin}, their bodies {@link Bodies}, what
 * they say {@link FamilyTalk}, playing on as your child {@link Heirs}. Rules and numbers: docs/ROLEPLAY.md. PROVISIONAL.
 */
public final class Family {
    private Family() {}
    /** Children who still live at home, and how long the raven takes to bring one. */
    public static final int MOST = 6, WAIT = 12000;
    /** What it takes to marry somebody of a city: dear friends, and this many good days together. */
    static final int DATES = 3;
    /** One child in this many is two children; one pair in three looks the same. */
    static final int TWINS = 12;

    public static void register(IEventBus bus) {
        Relatives.rules = new Bodies();
        FamilyNet.register(bus);
        var game = NeoForge.EVENT_BUS;
        game.addListener((ServerTickEvent.Post e) -> { if (e.getServer().getTickCount() % 20 == 0) second(e.getServer()); });
        game.addListener((RegisterCommandsEvent e) -> commands(e));
        Bodies.listen(game); Heirs.listen(game);
        TestMenu.add("Me", "Roleplay: a family", "A spouse and four children, from baby to grown up.", "family admin test", TestMenu.CLOSE);
        TestMenu.add("Me", "My children are 1 day older", "", "family admin age 1");
    }

    // ---- once a second ----

    private static void second(MinecraftServer s) {
        var k = Kin.of(s); if (k.all.isEmpty()) return;
        var here = new ArrayList<Person>();
        for (var p : s.getPlayerList().getPlayers()) if (!Creation.pending(p) && Kin.known(p) instanceof Person me) here.add(me);
        if (here.isEmpty()) return;
        k.setDirty();
        for (var c : List.copyOf(k.all.values())) {
            if (c.player != null || c.gone) continue;
            if (here.stream().noneMatch(me -> k.close(me, c))) continue;   // their days go on only while somebody of the family is here
            var was = c.stage(); c.age += 20;
            if (c.stage() != was) grew(s, k, c);
            if (!c.trip.isEmpty() && s.overworld().getGameTime() >= c.back) Work.home(s, k, c);
            if (c.own) { Work.own(s, k, c); continue; }
            Mood.day(c, s.overworld().getGameTime() / Kin.DAY, s.overworld().getRandom());
            Bodies.keep(s, k, c);
        }
        long now = s.overworld().getGameTime();
        for (var c : List.copyOf(k.coming)) if (now >= c.at()) for (int id : new int[] {c.mum(), c.dad()})
            if (k.get(id) instanceof Person parent && parent.player != null && s.getPlayerList().getPlayer(parent.player) instanceof ServerPlayer p && p.isAlive() && !p.isSpectator() && !WhiteRoom.in(p)) { k.coming.remove(c); arrive(p, k, c); break; }
        if (s.getTickCount() % 200 == 0) for (var p : s.getPlayerList().getPlayers()) FamilyNet.refresh(p);
    }

    /** The players who should hear about somebody: parents, spouse, and whoever raised the parents. */
    static List<ServerPlayer> ears(MinecraftServer s, Kin k, Person c) {
        var out = new ArrayList<ServerPlayer>();
        for (var p : s.getPlayerList().getPlayers()) if (Kin.known(p) instanceof Person me && me != c && k.close(me, c)) out.add(p);
        return out;
    }
    static Voice.Say say(Person c, String title, String text) { return new Voice.Say(Voice.FOLK, c.first(), title, Voice.FOLK.ink(text), "look:" + c.face()); }

    private static void grew(MinecraftServer s, Kin k, Person c) {
        if (Bodies.body(s, c) instanceof Citizen b) Bodies.dress(s, k, c, b);
        if (c.own) { if (c.grown()) c.news = 0; return; }
        for (var p : ears(s, k, c)) say(c, c.first() + " is a " + c.stage().word + " now", switch (c.stage()) {
            case TODDLER -> "Walks, falls over, walks again. They **follow you** if you ask them to.";
            case CHILD -> "Old enough to learn: **teach them something once a day**, and one of their scores goes up for good.";
            case TEEN -> "Ready for work: **farm, guard the house, travel**, or come and {+fight beside you}. Talk to them.";
            case ADULT -> "{+They can do everything now}, and start a family of their own. Traits: **" + eternia.look.Trait.names(c.traits) + "**.";
            default -> ""; }).to(p);
    }

    // ---- getting married ----

    private record Ask(UUID by, String what, long until) {}
    private static final Map<UUID, Ask> ASKS = new HashMap<>();

    static boolean married(Kin k, Person p) { return k.spouse(p) != null; }
    private static boolean related(Kin k, Person a, Person b) { return a == b || k.above(a, b) || k.above(b, a) || k.sibling(a, b); }
    static boolean ring(ServerPlayer p) { return p.isCreative() || count(p, Items.GOLD_INGOT) > 0 && count(p, Items.DIAMOND) > 0; }
    private static int count(ServerPlayer p, net.minecraft.world.item.Item i) { int n = 0; for (int s = 0; s < 36; s++) if (p.getInventory().getItem(s).is(i)) n += p.getInventory().getItem(s).getCount(); return n; }
    static boolean giveRing(ServerPlayer p) {
        if (!ring(p)) return false; if (p.isCreative()) return true;
        for (var want : new net.minecraft.world.item.Item[] {Items.GOLD_INGOT, Items.DIAMOND}) for (int s = 0; s < 36; s++) if (p.getInventory().getItem(s).is(want)) { p.getInventory().getItem(s).shrink(1); break; }
        return true;
    }
    static void wed(MinecraftServer s, Kin k, Person a, Person b, ServerPlayer at) {
        a.spouse = b.id; b.spouse = a.id; k.setDirty();
        var l = at.level();
        l.sendParticles(ParticleTypes.HEART, at.getX(), at.getY() + 1.6, at.getZ(), 30, 1.6, .8, 1.6, 0);
        l.sendParticles(ParticleTypes.CHERRY_LEAVES, at.getX(), at.getY() + 3.5, at.getZ(), 120, 2.5, .6, 2.5, 0);
        l.playSound(null, at.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1, 1.1f);
        Voice.CITY.say("A wedding!", "**" + a.name + "** and **" + b.name + "** are married. Throw something soft.").toAll(s);
    }
    /** Somebody of a city leaves it to live with this player. Another moves into their place a little later. */
    static Person marry(ServerPlayer p, AbstractVillager c) {
        var s = p.level().getServer(); var k = Kin.of(s); var me = Kin.me(p); var r = c.getRandom(); var is = eternia.folk.Being.of(c); var who = Relatives.who(c);
        var b = k.add(); b.name = who.name(); b.temper = who.temper(); b.size = c.getScale(); b.race = is.race(); b.blood = is.blood(); b.scores = is.all();
        if (c instanceof Citizen x) { b.look = x.look(); b.genes = x.genes(); } else { b.look = c instanceof Villager v ? eternia.folk.Being.dressed(is.look(), v.getVillagerData(), false) : is.look(); b.genes = is.genes(); }
        b.traits = eternia.look.Trait.roll(r); b.age = (long) Stage.ADULT.day * Kin.DAY; b.heart = 60; b.job = "follow"; b.boss = p.getUUID(); if (!c.getMainHandItem().isEmpty()) b.hand = eternia.maker.Made.write(s, c.getMainHandItem());
        Bodies.place(b, c.level(), c.blockPosition()); b.home = b.at; b.homeDim = b.dim;
        if (c instanceof Citizen x && !x.slot.isEmpty()) k.left.putInt(x.slot, k.left.getIntOr(x.slot, 0) + 1);
        if (c instanceof Villager v) for (var place : List.of(MemoryModuleType.HOME, MemoryModuleType.JOB_SITE, MemoryModuleType.POTENTIAL_JOB_SITE, MemoryModuleType.MEETING_POINT)) v.releasePoi(place);   // somebody else can have their bed and their work
        c.discard(); wed(s, k, me, b, p); Bodies.spawn(s, k, b);
        return b;
    }

    /** One player asks another. Returns what went wrong, or null. */
    static String propose(ServerPlayer p, ServerPlayer to) {
        var k = Kin.of(p.level().getServer());
        if (p == to) return "You already live with yourself.";
        if (Creation.pending(to) || p.level() != to.level() || p.distanceToSqr(to) > 24 * 24) return "Stand closer together for this.";
        var me = Kin.me(p); var you = Kin.me(to);
        if (married(k, me)) return "You are married to **" + k.spouse(me).name + "**."; if (married(k, you)) return "**" + you.name + "** is married.";
        if (related(k, me, you)) return "You are family already.";
        if (!ring(p)) return "You need a ring: **1 gold ingot** and **1 diamond**.";
        ask(p, to, "marry", "Will you marry me?", "**" + me.name + "** has a ring, and is holding it out to you.");
        return null;
    }
    private static void ask(ServerPlayer p, ServerPlayer to, String what, String title, String text) {
        ASKS.put(to.getUUID(), new Ask(p.getUUID(), what, p.level().getServer().getTickCount() + 1200L));
        Voice.FOLK.say(title, text).by(p).from(Self.name(p)).button("YES", "/family yes").button("NO", "/family no").to(to);
    }
    static String answer(ServerPlayer p, boolean yes) {
        var s = p.level().getServer(); var k = Kin.of(s); var a = ASKS.remove(p.getUUID());
        if (a == null || a.until < s.getTickCount() || !(s.getPlayerList().getPlayer(a.by) instanceof ServerPlayer by)) return "Nobody is asking you anything just now.";
        if (!yes) { Voice.FOLK.say("", "{-Not now.}").by(p).from(Self.name(p)).to(by); return null; }
        var me = Kin.me(p); var them = Kin.me(by);
        if (a.what.equals("child")) return me.spouse == them.id ? expect(k, them, me, s) : "You are not married.";
        if (married(k, me) || married(k, them) || related(k, me, them)) return "That is no longer possible.";
        if (!giveRing(by)) { Voice.FOLK.say("", "The ring is gone! {-You need 1 gold ingot and 1 diamond.}").by(p).from(Self.name(p)).to(by); return "**" + them.name + "** has lost the ring."; }
        wed(s, k, them, me, p); FamilyNet.refresh(by);
        return null;
    }
    /** Both go their own way. The children stay with everybody who raised them. */
    static String part(ServerPlayer p) {
        var s = p.level().getServer(); var k = Kin.of(s); var me = Kin.me(p); var b = k.spouse(me); if (b == null) return "You are not married.";
        me.spouse = b.spouse = 0; k.setDirty();
        if (b.player == null) { Bodies.leave(s, b); b.own = true; b.news = Long.MAX_VALUE; } else if (s.getPlayerList().getPlayer(b.player) instanceof ServerPlayer o) Voice.FOLK.say("It is over", "You are no longer married. {-The ring stays with you.}").by(p).from(me.name).to(o);
        return "You and **" + b.name + "** go your own ways.";
    }

    // ---- children ----

    static long small(Kin k, Person me) { return k.children(me).stream().filter(c -> !c.gone && !c.grown()).count(); }
    private static boolean expecting(Kin k, Person p) { return k.coming.stream().anyMatch(c -> c.mum() == p.id || c.dad() == p.id); }
    /** Why these two cannot have a child now, or null. */
    static String why(Kin k, Person a, Person b) {
        if (expecting(k, a) || expecting(k, b)) return "A child is **already on the way**.";
        return small(k, a) >= MOST || small(k, b) >= MOST ? "**" + MOST + " children** at home are enough. {-Wait until one has grown up.}" : null;
    }
    static String expect(Kin k, Person a, Person b, MinecraftServer s) {
        String no = why(k, a, b); if (no != null) return no;
        k.coming.add(new Kin.Coming(a.id, b.id, s.overworld().getGameTime() + WAIT)); k.setDirty();
        for (var x : new Person[] {a, b}) if (x.player != null && s.getPlayerList().getPlayer(x.player) instanceof ServerPlayer p) { Voice.GUILD.say("A child is on the way!", "The raven is told. It comes in **about 10 minutes**, wherever you are.").from("The raven").to(p); FamilyNet.refresh(p); }
        return null;
    }
    private static void arrive(ServerPlayer p, Kin k, Kin.Coming c) {
        var a = k.get(c.mum()); var b = k.get(c.dad()); if (a == null) return;
        var baby = k.born(a, b == null ? a : b, p.getRandom()); baby.heart = 20; baby.job = "follow"; baby.boss = p.getUUID();
        set(p, k, baby);
        if (small(k, a) < MOST && p.getRandom().nextInt(TWINS) == 0) {
            var twin = twin(k, baby, a, b == null ? a : b, p.getRandom()); set(p, k, twin);
            for (var o : ears(p.level().getServer(), k, baby)) say(baby, "Twins!", "The raven is out of breath. **" + baby.first() + "** and **" + twin.first() + "**" + (twin.look == baby.look ? ", {+alike as two eggs}" : "") + ". Another name: talk to them.").button("SEE", "/family").to(o);
            return;
        }
        for (var o : ears(p.level().getServer(), k, baby)) say(baby, "Say hello to " + baby.first() + "!", born(baby) + " Another name: talk to them.").button("SEE", "/family").to(o);
    }
    /** A brother or sister of the same day. */
    static Person twin(Kin k, Person of, Person a, Person b, net.minecraft.util.RandomSource r) {
        var c = k.born(a, b, r); c.heart = of.heart; c.job = of.job; c.boss = of.boss; c.twin = of.id; of.twin = c.id;
        if (r.nextInt(3) == 0) { c.look = of.look; c.genes = of.genes; c.race = of.race; c.blood = of.blood; c.size = of.size; }
        return c;
    }
    static String born(Person c) {
        var genes = eternia.look.Gene.list(c.genes);
        return "**A " + Kin.race(c) + "**, " + eternia.look.Trait.names(c.traits).replace(", ", " and ").toLowerCase(java.util.Locale.ROOT) + (genes.isEmpty() ? "" : ", with {+" + String.join("} and {+", genes.stream().map(g -> g.title.toLowerCase(java.util.Locale.ROOT)).toList()) + "}") + ".";
    }
    /** Puts a new child down beside a player, with feathers. */
    private static void set(ServerPlayer p, Kin k, Person c) {
        var l = p.level(); Bodies.place(c, l, Bodies.beside(l, p.blockPosition(), 2)); c.home = c.at; c.homeDim = c.dim; Bodies.spawn(l.getServer(), k, c);
        l.sendParticles(ParticleTypes.CLOUD, c.at.getX() + .5, c.at.getY() + .6, c.at.getZ() + .5, 20, .4, .4, .4, .02);
        l.playSound(null, c.at, SoundEvents.PARROT_FLY, SoundSource.NEUTRAL, 1, .8f); FamilyNet.refresh(p);
    }
    /** A healer knows a child who has nobody. */
    static String adopt(ServerPlayer p) {
        var k = Kin.of(p.level().getServer()); var me = Kin.me(p); var b = k.spouse(me);
        String no = why(k, me, b == null ? me : b); if (no != null) return no;
        var c = k.stranger(p.getRandom()); c.mum = me.id; c.dad = b == null ? 0 : b.id; c.age = (long) Stage.CHILD.day * Kin.DAY; c.heart = 10; c.job = "follow"; c.boss = p.getUUID(); c.look = Look.of(c.look).pack();
        String[] last = me.name.split(" "); if (last.length > 1) c.name = c.first() + " " + last[last.length - 1];
        set(p, k, c);
        say(c, "Are you my family now?", born(c) + " **" + c.first() + "** follows you. Show them their new home.").button("SEE", "/family").to(p);
        return null;
    }

    // ---- commands ----

    private static int tell(ServerPlayer p, String what) { if (what != null) Voice.FOLK.say("", what).from("Your family").icon(new ItemStack(Items.POPPY)).to(p); FamilyNet.refresh(p); return what == null ? 1 : 0; }

    private static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("roleplay").executes(c -> { FamilyNet.open(c.getSource().getPlayerOrException()); return 1; }));
        var root = Commands.literal("family").executes(c -> { FamilyNet.open(c.getSource().getPlayerOrException()); return 1; })
            .then(Commands.literal("propose").then(Commands.argument("player", EntityArgument.player()).executes(c -> { var p = c.getSource().getPlayerOrException(); return tell(p, propose(p, EntityArgument.getPlayer(c, "player"))); })))
            .then(Commands.literal("yes").executes(c -> { var p = c.getSource().getPlayerOrException(); return tell(p, answer(p, true)); }))
            .then(Commands.literal("no").executes(c -> { var p = c.getSource().getPlayerOrException(); return tell(p, answer(p, false)); }))
            .then(Commands.literal("part").executes(c -> { var p = c.getSource().getPlayerOrException(); return tell(p, part(p)); }))
            .then(Commands.literal("child").executes(c -> { var p = c.getSource().getPlayerOrException(); return tell(p, child(p)); }))
            .then(Commands.literal("end").executes(c -> { var p = c.getSource().getPlayerOrException(); return tell(p, Heirs.end(p)); }))
            .then(Commands.literal("name").then(Commands.argument("number", IntegerArgumentType.integer(1)).then(Commands.argument("name", StringArgumentType.greedyString()).executes(c -> {
                var p = c.getSource().getPlayerOrException(); return tell(p, name(p, IntegerArgumentType.getInteger(c, "number"), StringArgumentType.getString(c, "name"))); }))))
            .then(Commands.literal("heir").then(Commands.argument("number", IntegerArgumentType.integer(1)).executes(c -> { var p = c.getSource().getPlayerOrException(); return tell(p, Heirs.choose(p, IntegerArgumentType.getInteger(c, "number"))); })))
            .then(Commands.literal("call").then(Commands.argument("number", IntegerArgumentType.integer(1)).executes(c -> { var p = c.getSource().getPlayerOrException(); return tell(p, call(p, IntegerArgumentType.getInteger(c, "number"))); })));
        root.then(Commands.literal("admin").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("mortal").then(Commands.literal("on").executes(c -> mortal(c.getSource(), true))).then(Commands.literal("off").executes(c -> mortal(c.getSource(), false))))
            .then(Commands.literal("end").then(Commands.argument("player", EntityArgument.player()).executes(c -> { var p = EntityArgument.getPlayer(c, "player"); Heirs.fatal(p); c.getSource().sendSuccess(() -> Emphasis.CHAT.of("The story of **" + Self.name(p) + "** ends here."), true); return 1; })))
            .then(Commands.literal("age").then(Commands.argument("days", IntegerArgumentType.integer(1, 100)).executes(c -> { var p = c.getSource().getPlayerOrException(); return older(p, IntegerArgumentType.getInteger(c, "days")); })))
            .then(Commands.literal("hurry").executes(c -> { var k = Kin.of(c.getSource().getServer()); k.coming.replaceAll(x -> new Kin.Coming(x.mum(), x.dad(), 0)); for (var x : k.all.values()) if (!x.trip.isEmpty()) x.back = 0; return 1; }))
            .then(Commands.literal("twins").executes(c -> { var p = c.getSource().getPlayerOrException(); var k = Kin.of(c.getSource().getServer()); var me = Kin.me(p); var b = k.spouse(me) == null ? me : k.spouse(me); var one = k.born(me, b, p.getRandom()); one.job = "follow"; one.boss = p.getUUID(); set(p, k, one); set(p, k, twin(k, one, me, b, p.getRandom())); return 1; }))
            .then(Commands.literal("test").executes(c -> { example(c.getSource().getPlayerOrException()); return 1; })));
        e.getDispatcher().register(root);
    }
    private static int mortal(net.minecraft.commands.CommandSourceStack c, boolean on) {
        var k = Kin.of(c.getServer()); k.mortal = on; k.setDirty();
        c.sendSuccess(() -> Emphasis.CHAT.of(on ? "**Every death is the last one now.** Whoever dies plays on as their child, or starts a new life." : "**Deaths are ordinary again.**"), true); return 1;
    }
    /** Two players who are married ask each other; a spouse of the city says yes on their page. */
    static String child(ServerPlayer p) {
        var s = p.level().getServer(); var k = Kin.of(s); var me = Kin.me(p); var b = k.spouse(me);
        if (b == null) return "You need to be **married** first. Or ask a **healer** about a child who has nobody.";
        String no = why(k, me, b); if (no != null) return no;
        if (b.player == null) return expect(k, me, b, s);
        if (!(s.getPlayerList().getPlayer(b.player) instanceof ServerPlayer to)) return "**" + b.name + "** is not here.";
        ask(p, to, "child", "Shall we have a child?", "A raven would bring it, in about ten minutes."); return null;
    }
    static Person mine(ServerPlayer p, int id) { var k = Kin.of(p.level().getServer()); var c = k.get(id); var me = Kin.known(p); return c == null || me == null || c.player != null || c.gone || !k.close(me, c) ? null : c; }
    static String name(ServerPlayer p, int id, String to) {
        var c = mine(p, id); String n = Self.clean(to); if (c == null || c.grown()) return "That name is theirs now."; if (n.isEmpty()) return "Letters only, 2 to " + Self.LONGEST + ".";
        c.name = n.contains(" ") || !c.name.contains(" ") ? n : n + c.name.substring(c.name.indexOf(' ')); var s = p.level().getServer(); var k = Kin.of(s); k.setDirty();
        if (Bodies.body(s, c) instanceof Citizen b) Bodies.dress(s, k, c, b);
        return "**" + c.name + "**. That suits them.";
    }
    /** Brings somebody to the player, wherever they are. */
    static String call(ServerPlayer p, int id) {
        var c = mine(p, id); if (c == null) return "They don't know you.";
        var s = p.level().getServer(); var k = Kin.of(s);
        if (!c.trip.isEmpty()) return "**" + c.first() + "** is on a journey.";
        if (WhiteRoom.in(p) || !p.isAlive()) return "Not from here.";
        boolean was = c.own; Bodies.leave(s, c); c.own = false; c.job = "follow"; c.boss = p.getUUID(); Bodies.place(c, p.level(), Bodies.beside(p.level(), p.blockPosition(), 3)); Bodies.spawn(s, k, c); k.setDirty();
        return "**" + c.first() + "** " + (was ? "comes to visit." : "is here.");
    }

    /** For testing: everybody of this player's family is this many days older. */
    static int older(ServerPlayer p, int days) {
        var s = p.level().getServer(); var k = Kin.of(s); var me = Kin.me(p);
        for (var c : k.all.values()) if (k.above(me, c) && c.player == null) { var was = c.stage(); c.age += (long) days * Kin.DAY; if (c.stage() != was) grew(s, k, c); else if (Bodies.body(s, c) instanceof Citizen b) Bodies.dress(s, k, c, b); }
        k.setDirty(); FamilyNet.refresh(p); return 1;
    }
    static void example(ServerPlayer p) {
        var s = p.level().getServer(); var k = Kin.of(s); var me = Kin.me(p); var b = k.spouse(me); var l = p.level();
        if (b == null) { b = k.stranger(p.getRandom()); b.age = (long) Stage.ADULT.day * Kin.DAY; b.job = "home"; Bodies.place(b, l, Bodies.beside(l, p.blockPosition(), 3)); b.home = b.at; b.homeDim = b.dim; wed(s, k, me, b, p); Bodies.spawn(s, k, b); }
        for (var stage : new Stage[] {Stage.BABY, Stage.CHILD, Stage.TEEN, Stage.ADULT}) { var c = k.born(me, b, p.getRandom()); c.age = (long) stage.day * Kin.DAY + 100; c.job = "home"; c.heart = 50; set(p, k, c); }
    }
}
