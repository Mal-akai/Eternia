package eternia.folk;

import eternia.text.Voice;
import eternia.artisans.PlayerPoints;
import eternia.city.town.Town;
import eternia.economy.Money;
import eternia.hunt.Bounties;
import eternia.race.Face;
import eternia.race.Knack;
import eternia.rewards.Rewards;
import eternia.world.Disasters;
import eternia.world.Seasons;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Talking to someone. The server keeps who talks to whom, decides what can be asked and checks every answer. */
final class Talk {
    private Talk() {}
    /** Prices in copper. Friends pay less, see {@link Bonds#price}. */
    static final int MEAL = 10, NIGHT = 30, HEAL = 15, MEND = 60, RIDE = 10;
    /** The Crown hears people from this Guild rank on (D). */
    static final int AUDIENCE = 2;

    /** An open page: the person, and what could be answered when it was sent. */
    private record Page(AbstractVillager with, List<String> can, int story, int part, String text) {}
    private static final Map<UUID, Page> OPEN = new HashMap<>();

    static void open(ServerPlayer p, AbstractVillager v) {
        if (p.isSpectator() || !v.isAlive() || eternia.combat.Spar.with(p, v)) return;
        var who = Persona.of(v);
        if (OPEN.get(p.getUUID()) instanceof Page old && old.with != v) close(p);
        if (v instanceof Citizen c) c.talkTo(p);
        OPEN.put(p.getUUID(), new Page(v, List.of(), 0, 0, ""));
        if (v instanceof Citizen c && !c.made().isEmpty()) { voice(v, SoundEvents.VILLAGER_AMBIENT); MadeFolk.open(p, c); return; }
        if (v instanceof Citizen c && !c.kin().isEmpty()) { voice(v, SoundEvents.VILLAGER_AMBIENT); Relatives.rules.open(p, c); return; }
        eternia.margin.Margin.meets(p, id(who));
        String carried = delivered(p, who);
        if (carried == null) carried = Civic.delivered(p, who);
        var r = p.getRandom();
        boolean asleep = v.isSleeping();
        show(p, v, carried != null ? carried : asleep ? "Zzz... huh? {you}? It's the middle of the night..." : struck(p, who, r) instanceof String struck ? struck : who.line(Bonds.level(p, who.key()) >= 2 ? "friend" : "hello", r, you(p)));
        voice(v, SoundEvents.VILLAGER_AMBIENT);
    }
    /** What a stranger says to somebody who looks like that, now and then instead of a hello; null if nothing comes to mind. */
    private static String struck(ServerPlayer p, Persona who, RandomSource r) {
        if (Face.on(p) instanceof Face f && f.name().equals(who.name())) return Lines.pick(Lines.strings(Lines.at("see"), "my_face"), r);
        if (Bonds.points(p, who.key()) > 0 || who.story() != null || r.nextInt(3) == 0) return null;
        var first = Lines.strings(Lines.at("kinds", Knack.seen(p)), "first");
        return first.isEmpty() ? null : Lines.pick(first, r);
    }
    /** Whether this person has something small for what this player is, once a day. */
    private static boolean treats(ServerPlayer p, Persona who) { return List.of(Lines.text(Lines.at("kinds", Knack.told(p)), "role").split(" ")).contains(who.role()) && !Bonds.done(p, "kind", "treat"); }
    private static String treat(ServerPlayer p, Persona who) {
        if (!treats(p, who)) return "You had yours today. {-Come back tomorrow.}";
        Bonds.first(p, "kind", "treat");
        var kind = Lines.at("kinds", Knack.told(p));
        Rewards.give(p, new ItemStack(Lines.item(Lines.text(kind, "item")), kind.get("count").getAsInt()));
        return Lines.text(kind, "line");
    }
    /** For the launch test: the last words this player heard. */
    static String said(ServerPlayer p) { var page = OPEN.get(p.getUUID()); return page == null ? "" : page.text; }
    static boolean offers(ServerPlayer p, String id) { return OPEN.get(p.getUUID()) instanceof Page page && page.can.contains(id); }
    static void close(ServerPlayer p) {
        var page = OPEN.remove(p.getUUID());
        if (page != null && page.with instanceof Citizen c) c.goodbye(p);
    }
    static String you(ServerPlayer p) { var f = eternia.race.Face.on(p); return f != null ? f.name().split(" ")[0] : eternia.look.Self.name(p); }
    private static void voice(AbstractVillager v, SoundEvent s) {
        float pitch = .85f + (v.getUUID().hashCode() & 63) / 160f + (v.getScale() < .8f ? .5f : 0);
        v.level().playSound(null, v.blockPosition(), s, SoundSource.NEUTRAL, .5f, pitch);
    }

    private static String id(Persona who) { return who.story() == null ? who.key() : who.story().id(); }

    // ---- the page ----

    private static TalkSync.Option o(String id, String label, String hint) { return new TalkSync.Option(id, label, hint); }
    private static String cost(ServerPlayer p, Persona who, int copper) { return Money.format(Bonds.price(p, who.key(), copper)); }

    private static List<TalkSync.Option> menu(ServerPlayer p, AbstractVillager v, Persona who) {
        var out = new ArrayList<TalkSync.Option>();
        if (v instanceof Citizen c) {
            StoryTalk.menu(p, who, out);
            if (eternia.margin.Margin.ask(p, id(who)) instanceof eternia.margin.Margin.Ask a) out.add(o("margin:0", a.label(), a.hint()));
            if (c.sells()) out.add(o("shop", "Show me your goods", "buy and sell"));
            switch (who.role()) {
                case "cook" -> out.add(o("meal", "A hot meal, please", cost(p, who, MEAL) + ", heals over time"));
                case "wagoner", "harbourmaster", "broker" -> { for (String to : Town.trips(p.level(), who.city(), who.role())) out.add(o("ride:" + to, "Take me to " + Town.called(to), Town.homeward(who.city(), to) ? "free, nobody is left behind" : rides(p, to) == 0 ? "the first ride is free" : cost(p, who, RIDE))); }
                case "innkeeper" -> { out.add(o("meal", "A hot meal, please", cost(p, who, MEAL) + ", heals over time")); out.add(o("night", "A bed for a while", Bonds.done(p, "inn", "night") ? "tomorrow again" : cost(p, who, NIGHT) + ", full Mana and Stamina")); }
                case "healer" -> out.add(o("heal", "Heal me", Bounties.rankOf(p) < AUDIENCE ? "free for you" : cost(p, who, HEAL)));
                case "smith" -> out.add(o("mend", "Mend what I'm holding", mendable(p) ? cost(p, who, mendCost(p.getMainHandItem())) : "hold something worn"));
                case "trainer" -> out.add(o("lesson", "Teach me to fight", Bonds.done(p, "trainer", "lesson") ? "tomorrow again" : "free, once a day"));
                case "courtmage" -> out.add(o("lesson", "Teach me magic", Bonds.done(p, "courtmage", "lesson") ? "tomorrow again" : "free, once a day"));
                case "storyteller" -> out.add(o("story", "Tell me a story", ""));
                case "banker" -> out.add(o("bank", "Open my account", ""));
                case "guard", "captain" -> { if (!who.city().equals("settle")) out.add(o("ways", "Which way is...?", "lights the path")); }
                case "seneschal" -> out.add(o("audience", "I ask for an audience", "Guild rank " + Bounties.rankName(AUDIENCE) + " and up"));
                default -> { }
            }
            if (who.role().equals("trainer") || who.role().equals("captain")) out.add(o("spar", "Fight me!", "practice, nobody gets hurt"));
            for (var a : Citizen.town.asks(p, c)) out.add(o("town:" + a[0], a[1], a[2]));
            CivicTalk.menu(p, who, out);
            if (who.story() != null && !who.story().ask().isEmpty()) out.add(o("ask", "May I ask you something?", ""));
        }
        Relatives.rules.menu(p, v, out);
        if (treats(p, who)) out.add(o("treat", "Anything for my kind?", "once a day"));
        out.add(o("chat", "How are you?", ""));
        out.add(o("who", "Tell me about yourself", "race, scores, Mana, Tao"));
        out.add(o("news", "Any news?", ""));
        out.add(o("work", "Tell me about your work", ""));
        var f = Bonds.favour(p);
        boolean mine = f.getStringOr("from", "").equals(who.key());
        out.add(o("favour", mine ? "About that favour..." : "Can I help you?", mine ? "" : Bonds.done(p, who.key(), "favour") ? "tomorrow again" : "earn coins"));
        out.add(o("gift", "Give a present", "what you hold" + (Bonds.level(p, who.key()) >= 1 ? "; likes " + Lines.text(Lines.temper(who.temper()), "likes") : "")));
        out.add(o("bye", "Goodbye", ""));
        return out;
    }

    static void show(ServerPlayer p, AbstractVillager v, String text) { show(p, v, text, menu(p, v, Persona.of(v)), 0, 0); }
    static void show(ServerPlayer p, AbstractVillager v, String text, List<TalkSync.Option> options, int story, int part) {
        var who = Persona.of(v);
        int points = Bonds.points(p, who.key());
        OPEN.put(p.getUUID(), new Page(v, options.stream().map(TalkSync.Option::id).toList(), story, part, text));
        PacketDistributor.sendToPlayer(p, new TalkSync(v.getId(), who.name(), who.title(), Lines.text(Lines.temper(who.temper()), "title"), points, Bonds.level(points), who.say(text, you(p)), options));
    }
    /** The page of a made character: no temper and no friendship, only what somebody wrote for them. */
    static void made(ServerPlayer p, Citizen c, String title, String text, List<TalkSync.Option> options) {
        String said = c.who().say(text, you(p));
        OPEN.put(p.getUUID(), new Page(c, options.stream().map(TalkSync.Option::id).toList(), 0, 0, said));
        PacketDistributor.sendToPlayer(p, new TalkSync(c.getId(), c.who().name(), title, "", 0, 0, said, options));
    }
    static void shut(ServerPlayer p, AbstractVillager v) { PacketDistributor.sendToPlayer(p, new TalkSync(v.getId(), "", "", "", 0, 0, "", List.of())); OPEN.remove(p.getUUID()); }

    /** The player's answer. Anything that was not offered, or is out of reach by now, does nothing. */
    static void pick(ServerPlayer p, int entity, String id) {
        var page = OPEN.get(p.getUUID());
        if (page == null || page.with.getId() != entity) return;
        var v = page.with;
        if (id.isEmpty()) { close(p); return; }
        if (!page.can.contains(id) || !p.isAlive() || v.isRemoved() || v.level() != p.level() || v.distanceToSqr(p) > 64) return;
        if (v instanceof Citizen c) c.talkTo(p);
        if (v instanceof Citizen c && !c.made().isEmpty()) { MadeFolk.pick(p, c, id); return; }
        if (id.startsWith("heart:") || v instanceof Citizen k && !k.kin().isEmpty()) { Relatives.rules.pick(p, v, id); return; }
        var who = Persona.of(v);
        var r = p.getRandom();
        if (id.startsWith("way:")) { way(p, v, id.substring(4)); return; }
        if (id.startsWith("ride:")) { ride(p, v, who, id.substring(5)); return; }
        if (id.startsWith("town:")) { String said = Citizen.town.answer(p, (Citizen) v, id.substring(5)); if (said != null) show(p, v, said); else { shut(p, v); ((Citizen) v).goodbye(p); } return; }
        if (id.startsWith("spar:")) {
            String no = eternia.combat.Spar.refuse(p, (Citizen) v);
            if (no != null) { show(p, v, no); return; }
            shut(p, v); ((Citizen) v).goodbye(p);
            eternia.combat.Spar.start(p, (Citizen) v, eternia.combat.Spar.Level.values()[Integer.parseInt(id.substring(5))]);
            return;
        }
        if (id.startsWith("civic:")) { CivicTalk.pick(p, v, who, id); return; }
        if (id.startsWith("plot")) { StoryTalk.pick(p, v, who, id); return; }
        if (id.startsWith("margin:")) {
            int at = Integer.parseInt(id.substring(7)); var a = eternia.margin.Margin.ask(p, id(who));
            if (a == null) { show(p, v, "Hm? Never mind."); return; }
            if (at + 1 < a.pages().size()) { show(p, v, a.pages().get(at), List.of(o("margin:" + (at + 1), "Go on", "")), 0, 0); return; }
            eternia.margin.Margin.answered(p, a); show(p, v, a.pages().getLast()); return;
        }
        if (id.startsWith("ask")) { ask(p, v, who, id); return; }
        switch (id) {
            case "bye" -> { if (v instanceof Citizen c) c.say(who.line("bye", r, you(p)), 60); var with = v; shut(p, with); if (with instanceof Citizen c) c.goodbye(p); }
            case "back" -> show(p, v, who.line("chat", r, you(p)));
            case "chat" -> {
                String echo = r.nextInt(3) == 0 && who.story() != null ? eternia.story.Story.echo(p, who.story().id()) : null;
                String line = echo != null ? echo : who.line("chat", r, you(p));
                if (Bonds.first(p, who.key(), "chat")) line = grown(p, v, who, Bonds.CHAT, line);
                show(p, v, line);
            }
            case "work" -> show(p, v, r.nextInt(2) == 0 || who.village() && r.nextBoolean() ? Lines.pick(about(who, "about"), r) : Lines.pick(about(who, "tip").isEmpty() ? about(who, "about") : about(who, "tip"), r));
            case "news" -> { String here = v instanceof Citizen c && r.nextInt(3) > 0 ? Citizen.town.news(p, c) : null; show(p, v, here != null ? here : news(p, who, r)); }
            case "who" -> show(p, v, Being.about(v));
            case "treat" -> { voice(v, SoundEvents.VILLAGER_YES); show(p, v, treat(p, who)); }
            case "gift" -> gift(p, v, who);
            case "favour" -> favour(p, v, who);
            case "favour_yes" -> accept(p, v, who, false);
            case "favour_swap" -> accept(p, v, who, true);
            case "favour_no" -> { Bonds.favour(p, null); show(p, v, "That's all right. Another time."); }
            case "shop" -> {
                if (((Citizen) v).serving(p) instanceof net.minecraft.world.entity.player.Player other) { show(p, v, "One moment, {you}. **" + other.getGameProfile().name() + "** is at my counter. {-Ask again when they are done.}"); return; }
                shut(p, v); ((Citizen) v).trade(p);
            }
            case "bank" -> { shut(p, v); ((Citizen) v).goodbye(p); com.eternia.glory.shop.GloryShop.open(p); }
            case "meal", "night", "heal", "mend", "lesson" -> show(p, v, service(p, (Citizen) v, who, id));
            case "spar" -> {
                var options = new ArrayList<TalkSync.Option>();
                for (var x : eternia.combat.Spar.Level.values()) options.add(o("spar:" + x.ordinal(), x.label, x.hint + (eternia.combat.Spar.beaten(p, x) ? ", won" : ", a prize to win")));
                options.add(o("back", "Not now", ""));
                show(p, v, "A practice fight, with **the rules of every fight**. **First to " + eternia.combat.Spar.TOUCHES + " touches.** How do you want it?", options, 0, 0);
            }
            case "audience" -> show(p, v, audience(p, who));
            case "story" -> {
                var all = Lines.lists("stories", who.city());
                var options = new ArrayList<TalkSync.Option>();
                for (int i = 0; i < all.size(); i++) options.add(o("story:" + i, all.get(i).get(0), ""));
                options.add(o("back", "Maybe later", ""));
                show(p, v, "Which one will it be?", options, 0, 0);
            }
            case "more" -> tell(p, v, page.story, page.part + 1);
            case "ways" -> {
                var options = new ArrayList<TalkSync.Option>();
                if (eternia.story.Story.leads(p, who.city())) options.add(o("plot:way", "To my story", ""));
                // Whoever waits for your message comes first.
                if (Lines.favour(Bonds.favour(p).getStringOr("id", "")) instanceof Lines.Favour f && f.carries()) options.add(o("way:to_" + f.to(), "To " + title(f.to()), ""));
                if (Civic.letter(p) instanceof Lines.Favour f) options.add(o("way:to_" + f.to(), "To " + title(f.to()), ""));
                for (var w : WAYS.get(who.city()).entrySet()) options.add(o("way:" + w.getKey(), w.getValue(), ""));
                if (who.city().equals("veyr")) options.add(o("houses", "A Great House", "eight of them"));
                show(p, v, "Where do you want to go?", ways(p, v, options), 0, 0);
            }
            case "houses" -> show(p, v, "They stand left and right of the palace. **Which one?**", ways(p, v, new ArrayList<>(Cast.HOUSES.values().stream().map(h -> o("way:house_" + h.id(), h.name(), "")).toList())), 0, 0);
            default -> { if (id.startsWith("story:")) tell(p, v, Integer.parseInt(id.substring(6)), 1); }
        }
    }
    private static List<String> about(Persona who, String key) {
        var own = who.lines(key);
        return who.village() && (key.equals("tip") || who.role().equals("resident")) ? Lines.strings(Lines.at("village"), key) : own;
    }

    // ---- friendship ----

    /** Adds points and, at a new level, what that brings. Returns the line to say. */
    static String grown(ServerPlayer p, AbstractVillager v, Persona who, int n, String line) {
        int level = Bonds.add(p, who.key(), n + (n > 0 && eternia.look.Trait.has(p, eternia.look.Trait.CHARMING) ? 1 : 0) + (n > 0 && Knack.friendly(p) ? 1 : 0));
        if (v instanceof Villager w) w.getGossips().add(p.getUUID(), GossipType.MINOR_POSITIVE, 2);   // villagers have a memory of their own, which sets their prices
        ((ServerLevel) v.level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, v.getX(), v.getY() + v.getBbHeight() * .9, v.getZ(), 5, .3, .3, .3, 0);
        if (level < 0) return line;
        Bonds.told(p, who.key(), level);
        if (level >= 2) {
            Rewards.give(p, Rewards.satchel(level == 2 ? Rewards.Tier.COMMON : Rewards.Tier.UNCOMMON));
            eternia.fun.Fun.cheer(p, Lines.LEVELS.get(level).title().toUpperCase(Locale.ROOT) + "!", "**" + who.name() + "** and you are now {+" + Lines.LEVELS.get(level).title().toLowerCase(Locale.ROOT) + "s}.", 0x6fe08a);
        }
        return line + " " + Lines.LEVELS.get(level).line();
    }

    private static void gift(ServerPlayer p, AbstractVillager v, Persona who) {
        var held = p.getMainHandItem();
        var r = p.getRandom();
        if (held.isEmpty()) { show(p, v, words("gifts", "empty", r)); return; }
        if (Bonds.done(p, who.key(), "gift")) { show(p, v, words("gifts", "enough", r)); return; }
        boolean love = who.likes().stream().anyMatch(w -> Lines.matches(w, held));
        // What lies about everywhere is no present. Everything else is, and nothing rare is ever taken by mistake.
        boolean junk = !love && Stream.of("#minecraft:dirt", "#minecraft:sand", "#minecraft:cobblestone", "#minecraft:leaves", "minecraft:gravel", "minecraft:rotten_flesh", "minecraft:stick", "minecraft:wheat_seeds", "minecraft:cobblestone", "minecraft:cobbled_deepslate", "minecraft:netherrack", "minecraft:stone").anyMatch(w -> Lines.matches(w, held));
        if (junk) { show(p, v, words("gifts", "junk", r)); return; }
        if (!love && (held.getMaxStackSize() == 1 || held.getRarity().ordinal() > 0)) { show(p, v, "That's **too much**. You keep that, {you}. Something small will do."); return; }
        held.consume(1, p);
        Bonds.first(p, who.key(), "gift");
        voice(v, SoundEvents.VILLAGER_YES);
        if (love) ((ServerLevel) v.level()).sendParticles(ParticleTypes.HEART, v.getX(), v.getY() + v.getBbHeight() + .2, v.getZ(), 5, .3, .2, .3, 0);
        show(p, v, grown(p, v, who, love ? Bonds.GIFT_LOVED : Bonds.GIFT, words("gifts", love ? "love" : "ok", r)));
    }
    private static String words(String in, String key, RandomSource r) { return Lines.pick(Lines.strings(Lines.at(in), key), r); }

    // ---- favours ----

    /** Today's favour of this person, the same for everyone, or null on a day without one. */
    static Lines.Favour today(ServerPlayer p, Persona who) {
        var r = RandomSource.create(who.key().hashCode() * 31L + Bonds.today(p) * 7919);
        r.nextInt();
        var pool = Lines.FAVOURS.stream().filter(f -> f.from(who) && !(who.village() && f.carries()) && !f.isTo(who)).toList();
        // Someone with a story asks for what belongs to it.
        if (who.story() != null && pool.stream().anyMatch(f -> f.roles().contains(who.story().id()))) pool = pool.stream().filter(f -> f.roles().contains(who.story().id())).toList();
        return pool.isEmpty() || r.nextInt(5) == 0 ? null : pool.get(r.nextInt(pool.size()));
    }
    private static void favour(ServerPlayer p, AbstractVillager v, Persona who) {
        var r = p.getRandom();
        var doing = Bonds.favour(p);
        var f = Lines.favour(doing.getStringOr("id", ""));
        if (f != null && doing.getStringOr("from", "").equals(who.key())) {
            if (f.carries()) { show(p, v, words("favour_words", "carry", r).replace("{who}", whom(f.to())).replace("{where}", where(who, f.to())).replace("{what}", ""), List.of(o("favour_no", "I can't do it", ""), o("back", "I'm on my way", "")), 0, 0); return; }
            if (!take(p, f)) { show(p, v, words("favour_words", "wait", r).replace("{what}", f.what()), List.of(o("favour_no", "I can't do it", ""), o("back", "I'll find it", "")), 0, 0); return; }
            show(p, v, grown(p, v, who, Bonds.FAVOUR, f.thanks() + " " + paid(p, f, who)));
            return;
        }
        var offer = Bonds.done(p, who.key(), "favour") ? null : today(p, who);
        if (offer == null) { show(p, v, words("favour_words", "none", r)); return; }
        var options = new ArrayList<TalkSync.Option>();
        String pay = "pays " + Money.format(offer.coins());
        if (f != null) options.add(o("favour_swap", "Do this one instead", "drops the other")); else options.add(o("favour_yes", "I'll do it", pay));
        options.add(o("back", "Not now", ""));
        show(p, v, (f == null ? "" : words("favour_words", "busy", r).replace("{who}", doing.getStringOr("name", "someone")) + " ") + offer.ask(), options, 0, 0);
    }
    private static void accept(ServerPlayer p, AbstractVillager v, Persona who, boolean swap) {
        var f = today(p, who);
        if (f == null || Bonds.done(p, who.key(), "favour") || !swap && Lines.favour(Bonds.favour(p).getStringOr("id", "")) != null) { show(p, v, "Hm? Never mind."); return; }
        var t = new CompoundTag();
        t.putString("id", f.id()); t.putString("from", who.key()); t.putString("name", who.first());
        Bonds.favour(p, t);
        Voice.FOLK.say("", f.carries() ? "Talk to **" + whom(f.to()) + "** for me? " + where(who, f.to()) : "Bring me **" + f.what() + "**, then come and talk to me.").by(v).from(who.name()).to(p);
        show(p, v, "Thank you, {you}! " + (f.carries() ? "**" + big(whom(f.to())) + "**, remember." : "**" + f.what() + "**. I'll be here, or at home at night."));
    }
    /** Who a favour leads to: a trade, or one person by their id. */
    private static String big(String s) { return Character.toUpperCase(s.charAt(0)) + s.substring(1); }
    static String title(String to) { var c = Cast.PEOPLE.get(to); return c != null ? c.name() : Lines.text(Lines.role(to), "title"); }
    static String whom(String to) { var c = Cast.PEOPLE.get(to); return c != null ? c.name() + ", " + c.title() : "the " + title(to); }
    /** How to find them: a guard shows the way, and the wagon goes there first if they live in the other city. */
    private static String where(Persona from, String to) {
        var c = Cast.PEOPLE.get(to);
        return c == null || c.city().equals(from.city()) ? "**Ask a guard** for the way." : "They are in **" + Town.called(c.city()) + "**: a **wagon** or a **barge** goes that way. Then ask a guard.";
    }
    static int have(ServerPlayer p, Lines.Favour f) { int n = 0; for (int i = 0; i < 36; i++) if (f.wants(p.getInventory().getItem(i))) n += p.getInventory().getItem(i).getCount(); return n; }
    /** Takes what was asked for, all of it or nothing. */
    static boolean take(ServerPlayer p, Lines.Favour f) {
        var bag = p.getInventory();
        if (have(p, f) < f.count()) return false;
        int left = f.count();
        for (int i = 0; i < 36 && left > 0; i++) if (f.wants(bag.getItem(i))) { int n = Math.min(left, bag.getItem(i).getCount()); bag.getItem(i).shrink(n); left -= n; }
        bag.setChanged();
        return true;
    }
    /** Coins, and a Guild point for the first three favours of a day. */
    private static String paid(ServerPlayer p, Lines.Favour f, Persona from) {
        Bonds.favour(p, null);
        Bonds.first(p, from.key(), "favour");
        int copper = Civic.coins(p, f.coins());
        Money.reward(p, copper);
        boolean point = Bonds.counts(p);
        if (point) Bounties.esteem(p, 1);
        int merit = Civic.helped(p, from);
        return "{+You got " + Money.format(copper) + (point ? merit > 0 ? ", 1 Guild point" : " and 1 Guild point" : "") + (merit > 0 ? " and " + merit + " Merit" : "") + ".}";
    }
    /** Words carried to this person: they answer, and pay for the one who sent them. Null if there were none. */
    private static String delivered(ServerPlayer p, Persona who) {
        var t = Bonds.favour(p);
        var f = Lines.favour(t.getStringOr("id", ""));
        if (f == null || !f.carries() || who.village() || !f.isTo(who)) return null;
        var from = new Persona(t.getStringOr("from", ""), t.getStringOr("name", "them"), "cheerful", "resident", "", false);
        if (!Cast.PEOPLE.containsKey(f.to()) && !from.city().equals(who.city())) return null;   // the smith of this city, not of the other one
        int level = Bonds.add(p, from.key(), Bonds.FAVOUR);
        if (level >= 0) {
            Bonds.told(p, from.key(), level);
            if (level >= 2) Rewards.give(p, Rewards.satchel(level == 2 ? Rewards.Tier.COMMON : Rewards.Tier.UNCOMMON));
        }
        return f.reply().replace("{kin}", from.name() + "'s family") + " " + paid(p, f, from) + " **" + from.name() + "** will remember this.";
    }

    // ---- services ----

    private static boolean pays(ServerPlayer p, Persona who, int copper) { return p.isCreative() || Money.charge(p, Bonds.price(p, who.key(), copper)); }
    private static boolean mendable(ServerPlayer p) { return p.getMainHandItem().isDamaged(); }
    /** What mending costs: all of it for something about to break. */
    static int mendCost(ItemStack s) { return Math.max(5, Math.round(MEND * (float) s.getDamageValue() / Math.max(1, s.getMaxDamage()))); }

    private static String service(ServerPlayer p, Citizen c, Persona who, String id) {
        String poor = "You're short on coins. {-That costs " + "%s.}" + " The **bank** has yours, or the **Guild board** pays well.";
        var l = (ServerLevel) c.level();
        switch (id) {
            case "meal" -> {
                if (!pays(p, who, MEAL)) return poor.formatted(cost(p, who, MEAL));
                p.getFoodData().eat(20, 1);
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
                l.playSound(null, p.blockPosition(), SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, .6f, 1);
                return "Eat up while it's hot! {+You're full, and your wounds are closing.}";
            }
            case "night" -> {
                if (Bonds.done(p, "inn", "night")) return "You slept already today. {-Come back tomorrow.}";
                if (!pays(p, who, NIGHT)) return poor.formatted(cost(p, who, NIGHT));
                Bonds.first(p, "inn", "night");
                p.setHealth(p.getMaxHealth());
                PlayerPoints.fill(p);
                eternia.mythic.Mythic.rested(p);
                return "Upstairs, second door. ...There, you look human again. Or whatever you are. {+Health, Mana and Stamina are full}, and Mythic abilities are charged.";
            }
            case "heal" -> {
                var bad = p.getActiveEffects().stream().map(MobEffectInstance::getEffect).filter(e -> e.value().getCategory() == MobEffectCategory.HARMFUL).toList();
                if (bad.isEmpty() && p.getHealth() >= p.getMaxHealth()) return "There's nothing wrong with you. Off you go!";
                if (Bounties.rankOf(p) >= AUDIENCE && !pays(p, who, HEAL)) return poor.formatted(cost(p, who, HEAL));
                bad.forEach(p::removeEffect);
                p.setHealth(p.getMaxHealth());
                p.clearFire();
                l.sendParticles(ParticleTypes.HEART, p.getX(), p.getY() + 1.6, p.getZ(), 6, .4, .3, .4, 0);
                l.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 1.3f);
                return "Hold still... done. {+Your wounds are closed and the poison is out.} Try to keep the blood inside next time.";
            }
            case "mend" -> {
                var s = p.getMainHandItem();
                if (!s.isDamaged()) return "**Hold the worn thing in your hand** and I'll see to it.";
                int copper = mendCost(s);
                if (!pays(p, who, copper)) return poor.formatted(cost(p, who, copper));
                p.getMainHandItem().setDamageValue(0);   // not s: paying swaps the whole bag for a counted copy
                l.playSound(null, c.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.NEUTRAL, .7f, 1.1f);
                return "Clang, clang... there. {+Good as new.} Now stop hitting rocks with it.";
            }
            default -> {
                boolean magika = who.role().equals("courtmage");
                if (Bonds.done(p, who.role(), "lesson")) return "That's enough for one day. {-Tomorrow}, bright and early.";
                if (!PlayerPoints.lesson(p, magika, 5)) return "Your soul has {-no Monarch} to teach yet. The **trainer** at the yard can still teach your body.";
                Bonds.first(p, who.role(), "lesson");
                return magika ? "Breathe in. Hold the Mana. Now let go of only half. ...Good! {+Your Magika grew stronger.}" : "Feet apart. Elbow in. Again. Again! ...Better. {+Your body grew stronger.}";
            }
        }
    }

    /** Rides are counted by where they go. The wagon to Ordel came first, hence its short name. */
    private static String ticket(String to) { return to.equals("ordel") ? "wagon" : "ride_" + to; }
    private static int rides(ServerPlayer p, String to) { return Bonds.with(p, ticket(to)).getIntOr("rides", 0); }
    /** The wagon and the barge between the cities. The first ride out is free, and so is every ride back: nobody is stranded without a coin. */
    private static void ride(ServerPlayer p, AbstractVillager v, Persona who, String to) {
        boolean boat = who.role().equals("harbourmaster");
        if (!Town.trips(p.level(), who.city(), who.role()).contains(to)) { show(p, v, boat ? "Not today. {-The water is closed.}" : "Not today. {-The road is closed.}"); return; }
        if (p.isPassenger() || p.getVehicle() != null) { show(p, v, "One thing at a time. **Get down from that** first."); return; }
        boolean home = Town.homeward(who.city(), to); int n = rides(p, to);
        if (n > 0 && !home && !pays(p, who, RIDE)) { show(p, v, "That's **" + cost(p, who, RIDE) + "**, and you haven't got it. " + (boat ? "{-The tide doesn't take promises.}" : "{-The horses don't take promises.}")); return; }
        shut(p, v); if (v instanceof Citizen c) c.goodbye(p);
        if (!Town.travel(p, who.city(), to)) return;
        var b = Bonds.with(p, ticket(to)); b.putInt("rides", n + 1); Bonds.put(p, ticket(to), b);
        p.level().playSound(null, p.blockPosition(), boat ? SoundEvents.BOAT_PADDLE_WATER : SoundEvents.HORSE_GALLOP, SoundSource.NEUTRAL, 1, .9f);
        if (n == 0 && !home) Voice.FOLK.say("", "When you want to go home, come to me, right here. **Going back is always free.** The next ride to " + Town.called(to) + " is **" + Money.format(RIDE) + "**.").from(boat ? "The harbour master" : "The wagoner").to(p);
    }

    /** The Crown's thanks: once for every Guild rank from D up. */
    private static String audience(ServerPlayer p, Persona who) {
        int rank = Bounties.rankOf(p);
        if (rank < AUDIENCE) return "The Crown hears those the Guild trusts. You are rank **" + Bounties.rankName(rank) + "**. {-Come back at rank " + Bounties.rankName(AUDIENCE) + ".}";
        var b = Bonds.with(p, "crown");
        int thanked = b.getIntOr("rank", AUDIENCE - 1);
        if (thanked >= rank) return "The Crown has not forgotten you, {you}. **Rise to the next Guild rank** and there will be more to say.";
        b.putInt("rank", thanked + 1); Bonds.put(p, "crown", b);
        int now = thanked + 1, coins = 100 * now;
        Rewards.give(p, Rewards.satchel(Rewards.Tier.values()[Math.min(4, now / 2)]));
        Money.reward(p, coins);
        return "Stand here. No, not there, that's wet paint. {you}, for your rank **" + Bounties.rankName(now) + "** the Crown thanks you with {+" + Money.format(coins) + " and a satchel}." + (now < rank ? " **Ask again**, there is more." : "");
    }

    private static void tell(ServerPlayer p, AbstractVillager v, int story, int part) {
        var all = Lines.lists("stories", Persona.of(v).city());
        var s = all.get(Math.clamp(story, 0, all.size() - 1));
        if (part >= s.size()) { show(p, v, "...and that is where it ends. For now."); return; }
        show(p, v, s.get(part), part + 1 < s.size() ? List.of(o("more", "And then?", ""), o("back", "I have to go", "")) : List.of(o("story", "Another one!", ""), o("back", "Thank you", "")), story, part);
    }

    // ---- the way ----

    /** Leaves out what this city does not have, and adds the way back. */
    private static List<TalkSync.Option> ways(ServerPlayer p, AbstractVillager v, List<TalkSync.Option> options) {
        options.removeIf(x -> x.id().startsWith("way:") && (Citizen.town == null || Citizen.town.place(p.level(), (Citizen) v, x.id().substring(4), 0) == null));
        options.add(o("back", "Never mind", ""));
        return options;
    }
    private static String place(Persona from, String to) { return to.startsWith("house_") ? Cast.HOUSES.get(to.substring(6)).name() : to.startsWith("to_") ? title(to.substring(3)) : WAYS.get(from.city()).get(to); }

    /** The questions this person answers, and the answer to one of them. */
    private static void ask(ServerPlayer p, AbstractVillager v, Persona who, String id) {
        var all = who.story().ask();
        var options = new ArrayList<TalkSync.Option>();
        for (int i = 0; i < all.size(); i++) if (!id.equals("ask:" + i)) options.add(o("ask:" + i, all.get(i).get(0), ""));
        options.add(o("back", "That's all, thank you", ""));
        show(p, v, id.equals("ask") ? "Ask away." : all.get(Integer.parseInt(id.substring(4))).get(1), options, 0, 0);
    }

    /** What a guard can lead to, by city. */
    static final Map<String, Map<String, String>> WAYS = new HashMap<>();
    private static void ways(String city, String... all) { var to = new java.util.LinkedHashMap<String, String>(); for (int i = 0; i < all.length; i += 2) to.put(all[i], all[i + 1]); WAYS.put(city, to); }
    static {
        ways("ordel", "commons", "The Commons Hall", "clinic", "The clinic", "inn", "The inn", "guild", "The Guild", "bank", "The bank", "market", "The market", "smithy", "The smithy", "mason", "Bricks and slates", "dispensary", "The dispensary", "kitchen", "The public kitchen", "seedhouse", "The seed house", "mill", "The mill", "quay", "The boats", "wagons", "The wagons");
        ways("thessa", "exchange", "The Exchange", "berths", "The ferry", "clinic", "The clinic", "inn", "The inn", "guild", "The Guild", "bank", "The bank", "market", "The market", "smithy", "The smithy", "court", "The bricklayer", "chandler", "The chandlery", "glassworks", "The glassworks", "shipyard", "The ships on the slips", "highstore", "The High Store", "gardens", "The Wind Gardens", "light", "The light", "brokers", "The carts to Harth");
        ways("harth", "exchange", "The Exchange", "wagons", "The wagons", "clinic", "The clinic", "inn", "The inn", "guild", "The Guild", "bank", "The bank", "market", "The market", "smithy", "The smithy", "joiner", "Boards and beams", "roadstore", "Stones and shingles", "sawmill", "The sawmill", "wheelwright", "The cartwright", "saddler", "The saddler", "wayhouse", "The Wayhouse", "courier", "The courier", "court", "The Bound Stones");
        ways("veyr", "guild", "The Guild", "infirmary", "The infirmary", "inn", "The inn", "bank", "The bank", "forge", "The forge", "market", "The market", "library", "The library", "training", "The training yard", "theatre", "The theatre", "palace", "The palace", "wagons", "The wagons to Ordel, Keldran and Serevan");
        ways("serevan", "hearth", "The fire in Refuge Court", "council", "The council", "court", "The Court of Passage", "welcome", "The welcome house", "refuge", "A free bed", "clinic", "The clinic", "inn", "The inn", "guild", "The Guild", "bank", "The bank", "market", "The market", "smithy", "The smithy", "works", "Stone, slates and beams", "inspection", "The Pass Stores", "greenhouse", "The glass house", "gate", "The gate and the wall", "highwalk", "The High Walk", "cairns", "Cairn Garden", "wagons", "The wagons");
        ways("keldran", "assembly", "The Assembly Forge", "kitchen", "The Kitchen of Moss", "clinic", "The clinic", "inn", "The inn", "guild", "The Guild", "bank", "The bank", "market", "The market", "smithy", "The smithy", "mason", "Basalt and clay tiles", "bramble", "Bramble's", "assay", "The Assay Hall", "seeds", "The Seed House", "mine", "The mine", "memorial", "The memorial", "lookout", "The lookout", "wagons", "The wagons");
    }
    private record Trail(List<Vec3> dots, long until) {}
    private static final Map<UUID, Trail> TRAILS = new HashMap<>();

    private static void way(ServerPlayer p, AbstractVillager v, String place) {
        var l = p.level();
        var to = Citizen.town == null ? null : Citizen.town.place(l, (Citizen) v, place, 0);
        if (to == null) { show(p, v, "I don't know that one."); return; }
        light(p, Citizen.town.route(l, p.blockPosition(), to));
        int far = (int) Math.sqrt(p.blockPosition().distSqr(to));
        show(p, v, place(Persona.of((Citizen) v), place) + "? {+Follow the lights.} It's **" + far + " blocks** " + side(to.getX() - p.getX(), to.getZ() - p.getZ()) + ".");
    }
    /** Lights the way along these points, for this player only. */
    static void light(ServerPlayer p, List<net.minecraft.core.BlockPos> through) {
        var dots = new ArrayList<Vec3>();
        Vec3 at = p.position();
        for (var q : through) {
            var next = Vec3.atBottomCenterOf(q);
            for (double d = 0, far = at.distanceTo(next); d < far; d += 1.5) dots.add(at.lerp(next, d / far).add(0, .4, 0));
            at = next;
        }
        TRAILS.put(p.getUUID(), new Trail(dots, p.level().getGameTime() + 1200));
    }
    static String side(double x, double z) { return Math.abs(x) > Math.abs(z) ? x > 0 ? "east" : "west" : z > 0 ? "south" : "north"; }
    /** The lights that lead there, seen only by the one who asked, brightest just ahead. */
    static void trail(ServerPlayer p) {
        var t = TRAILS.get(p.getUUID());
        if (t == null) return;
        if (t.dots.isEmpty() || p.level().getGameTime() > t.until || t.dots.getLast().distanceToSqr(p.position()) < 25) { TRAILS.remove(p.getUUID()); return; }
        int near = 0; double best = 1e9;
        for (int i = 0; i < t.dots.size(); i++) { double d = t.dots.get(i).distanceToSqr(p.position()); if (d < best) { best = d; near = i; } }
        for (int i = near; i < Math.min(t.dots.size(), near + 14); i++) { var d = t.dots.get(i); p.level().sendParticles(p, ParticleTypes.END_ROD, true, true, d.x, d.y, d.z, 1, .05, .05, .05, 0); }
    }

    // ---- what they notice ----

    static String news(ServerPlayer p, Persona who, RandomSource r) {
        var l = p.level();
        var all = new ArrayList<String>();
        var there = Lines.CITIES.get(who.city());
        var from = Lines.at("news"); var here = there == null ? from : there.getAsJsonObject("news");
        String season = Seasons.season(l).name().toLowerCase(Locale.ROOT);
        all.addAll(Lines.strings(here.has(season) ? here : from, season));
        var climate = Disasters.climate(l);
        if (climate != Disasters.Climate.NONE) { all.addAll(Lines.strings(from, climate.name())); all.addAll(Lines.strings(from, climate.name())); }
        if (l.isRaining()) all.addAll(Lines.strings(from, "rain"));
        if (l.isDarkOutside() && !who.village()) all.addAll(Lines.strings(here, "night"));
        if (Bonds.level(p, who.key()) >= 2 && !who.village()) all.addAll(Lines.strings(from, "friend"));
        for (var other : p.level().getServer().getPlayerList().getPlayers()) if (other != p && Bounties.rankOf(other) > 0) all.add("**" + you(other) + "** made Guild rank **" + Bounties.rankName(Bounties.rankOf(other)) + "**. Are you going to let that stand?");
        // One in three is about today, one about the city, the rest are things worth knowing.
        int kind = r.nextInt(3);
        if (kind == 1 && there != null) return Lines.pick(Lines.strings(here, who.city()), r);
        if (kind == 1 && !who.village() && r.nextInt(5) == 0) { var known = Town.ALL.stream().filter(t -> t.ready(l)).toList(); if (!known.isEmpty()) return Lines.pick(Lines.strings(Lines.CITIES.get(known.get(r.nextInt(known.size())).id).getAsJsonObject("news"), "veyr"), r); }
        if (r.nextInt(6) == 0 && eternia.land.Chronicle.gossip(l, r) instanceof String told) return told;
        if (r.nextInt(6) == 0 && !who.village() && eternia.statue.Statues.gossip(l, who.city(), r) instanceof String told) return told;
        if (r.nextInt(6) == 0 && eternia.settle.Settle.gossip(l, r) instanceof String told) return told;
        if (kind == 1 && !who.village()) return Lines.pick(Lines.strings(from, "veyr"), r);
        return kind == 0 ? Lines.pick(all, r) : Lines.pick(Lines.strings(here, "always"), r);
    }

    /** What someone says about a player who walks by. */
    static String notice(ServerPlayer p, Citizen c) {
        var who = c.who(); var r = p.getRandom(); var l = p.level();
        int level = Bonds.level(p, who.key()), rank = Bounties.rankOf(p);
        var see = Lines.at("see");
        if (r.nextInt(4) == 0 && eternia.land.Chronicle.greet(p, r) instanceof String known) return known;
        var can = new ArrayList<String>();
        if (p.getHealth() < p.getMaxHealth() * .4f) can.add("hurt");
        else if (level >= 1 && r.nextInt(3) > 0) return who.line("bubble", r, you(p));
        else {
            String race = Knack.seen(p);
            if (Face.on(p) instanceof Face f && f.name().equals(who.name())) return Lines.pick(Lines.strings(see, "my_face"), r);
            if (see.has(race)) can.add(race);
            if (l.isThundering()) can.add("thunder"); else if (l.isRaining()) can.add("rain");
            if (l.isDarkOutside()) can.add("night");
            if (rank >= 3) can.add("rank");
            if (Civic.noble(p)) can.add("noble");
            if (Civic.house(p) != null) can.add(Civic.house(p).id().equals(Cast.houseOf(who.key())) ? "housemate" : "house");
            if (p.getMainHandItem().is(net.minecraft.tags.ItemTags.SWORDS) || p.getMainHandItem().is(net.minecraft.tags.ItemTags.AXES)) can.add("weapon");
        }
        String key = can.isEmpty() ? "" : can.get(r.nextInt(can.size()));
        if (key.isEmpty() || !key.equals("hurt") && r.nextInt(3) == 0) return who.say(Lines.CITIES.containsKey(who.city()) && r.nextInt(4) == 0 ? Lines.pick(Lines.strings(Lines.CITIES.get(who.city()), "bubbles"), r) : Lines.pick(Lines.strings(Lines.temper(who.temper()), "bubble").stream().filter(s -> (!s.contains("{you}") || level > 0) && (!s.contains("Veyr") || who.city().equals("veyr"))).toList(), r), you(p));
        return Lines.pick(Lines.strings(see, key), r).replace("{you}", you(p)).replace("{rank}", Bounties.rankName(rank)).replace("{house}", Civic.house(p) == null ? "" : Civic.house(p).name());
    }
    static void forget(ServerPlayer p) { close(p); TRAILS.remove(p.getUUID()); Citizen.forget(p.getUUID()); }
}
